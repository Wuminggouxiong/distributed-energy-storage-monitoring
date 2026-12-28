package com.desslms.service;

import com.desslms.common.BusinessException;
import com.desslms.config.MonitoringProperties;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import com.desslms.mapper.BatteryDataMapper;
import com.desslms.mapper.DeviceMapper;
import com.desslms.simulation.SimulationDataCollector;
import com.desslms.simulation.SimulationRuntime;
import com.desslms.vo.BatteryDataVO;
import com.desslms.vo.DeviceMonitorVO;
import com.desslms.vo.DeviceVO;
import com.desslms.vo.FaultInjectionVO;
import com.desslms.vo.SimulationStatusVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class MonitoringService {

    private static final Logger log = LoggerFactory.getLogger(MonitoringService.class);

    private final DeviceMapper deviceMapper;
    private final BatteryDataMapper batteryDataMapper;
    private final DeviceService deviceService;
    private final SimulationDataCollector dataCollector;
    private final AlarmService alarmService;
    private final AssessmentService assessmentService;
    private final SimulationRuntime runtime;
    private final MonitoringProperties properties;
    private final AtomicBoolean collecting = new AtomicBoolean(false);

    public MonitoringService(DeviceMapper deviceMapper, BatteryDataMapper batteryDataMapper,
                             DeviceService deviceService, SimulationDataCollector dataCollector,
                             AlarmService alarmService, AssessmentService assessmentService,
                             SimulationRuntime runtime, MonitoringProperties properties) {
        this.deviceMapper = deviceMapper;
        this.batteryDataMapper = batteryDataMapper;
        this.deviceService = deviceService;
        this.dataCollector = dataCollector;
        this.alarmService = alarmService;
        this.assessmentService = assessmentService;
        this.runtime = runtime;
        this.properties = properties;
    }

    /**
     * 执行一轮采集：采集器生成数据，监测服务负责存储，告警服务独立判断异常。
     */
    public int collectOnce() {
        if (!collecting.compareAndSet(false, true)) {
            return 0;
        }
        try {
            List<EnergyDevice> devices = deviceMapper.selectCollectableBatteries();
            List<Long> collectedDeviceIds = new ArrayList<>();
            LocalDateTime collectedAt = LocalDateTime.now();
            for (EnergyDevice device : devices) {
                BatteryData data = dataCollector.collect(device);
                batteryDataMapper.insert(data);
                alarmService.evaluateBatteryData(data);
                collectedDeviceIds.add(device.getId());
            }
            if (!collectedDeviceIds.isEmpty()) {
                long tick = runtime.incrementTick();
                runtime.markCollected(collectedAt);
                if (properties.getAssessmentEveryTicks() > 0
                        && tick % properties.getAssessmentEveryTicks() == 0) {
                    for (Long deviceId : collectedDeviceIds) {
                        try {
                            assessmentService.evaluate(deviceId);
                        } catch (Exception ex) {
                            log.warn("设备 {} 自动寿命评估失败：{}", deviceId, ex.getMessage());
                        }
                    }
                }
            }
            return collectedDeviceIds.size();
        } finally {
            collecting.set(false);
        }
    }

    public SimulationStatusVO simulationStatus() {
        return new SimulationStatusVO(runtime.isRunning(), properties.getIntervalMs(),
                runtime.getTicks(), runtime.getLastCollectTime());
    }

    public FaultInjectionVO injectFault(Long deviceId, String faultType) {
        EnergyDevice device = deviceService.requireDevice(deviceId);
        if (!"BATTERY".equals(device.getDeviceType())) {
            throw BusinessException.badRequest("只能对电池组注入模拟异常");
        }
        if (!"ONLINE".equals(device.getStatus())) {
            throw BusinessException.badRequest("设备必须处于在线状态才能注入模拟异常");
        }
        int ticks = 3;
        dataCollector.injectFault(deviceId, faultType, ticks);
        return new FaultInjectionVO("模拟异常已注入，将在接下来的采集中生效", ticks);
    }

    public List<DeviceMonitorVO> overview(Long stationId, String deviceType) {
        String type = deviceType == null || deviceType.isBlank() ? "BATTERY" : deviceType;
        return deviceService.listAll(stationId, type).stream().map(device -> new DeviceMonitorVO(
                device.getId(), device.getDeviceCode(), device.getDeviceName(), device.getStationId(), device.getStationName(),
                device.getDeviceType(), device.getStatus(), device.getModel(), device.getLatestData()
        )).toList();
    }

    public BatteryDataVO latest(Long deviceId) {
        requireBattery(deviceId);
        return ViewMapper.batteryData(batteryDataMapper.selectLatestByDeviceId(deviceId));
    }

    public List<BatteryDataVO> history(Long deviceId, LocalDateTime startTime, LocalDateTime endTime, Integer limit) {
        requireBattery(deviceId);
        LocalDateTime end = endTime == null ? LocalDateTime.now() : endTime;
        LocalDateTime start = startTime == null ? end.minusHours(properties.getHistoryDefaultHours()) : startTime;
        if (start.isAfter(end)) {
            throw BusinessException.badRequest("开始时间不能晚于结束时间");
        }
        Integer safeLimit = limit == null ? null : Math.max(1, Math.min(limit, 100_000));
        return batteryDataMapper.selectHistory(deviceId, start, end, safeLimit).stream()
                .map(ViewMapper::batteryData)
                .toList();
    }

    private void requireBattery(Long deviceId) {
        DeviceVO device = deviceService.detail(deviceId);
        if (!"BATTERY".equals(device.getDeviceType())) {
            throw BusinessException.badRequest("只有电池组设备提供电压、电流、温度等监测数据");
        }
    }
}
