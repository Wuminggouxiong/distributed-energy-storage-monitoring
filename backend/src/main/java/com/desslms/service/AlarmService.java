package com.desslms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.common.BusinessException;
import com.desslms.common.PageResult;
import com.desslms.config.MonitoringProperties;
import com.desslms.dto.AlarmHandleRequest;
import com.desslms.entity.AlarmRecord;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import com.desslms.mapper.AlarmRecordMapper;
import com.desslms.vo.AlarmStatisticsVO;
import com.desslms.vo.AlarmVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlarmService {

    private final AlarmRecordMapper alarmRecordMapper;
    private final MonitoringProperties properties;

    public AlarmService(AlarmRecordMapper alarmRecordMapper, MonitoringProperties properties) {
        this.alarmRecordMapper = alarmRecordMapper;
        this.properties = properties;
    }

    @Transactional
    public void evaluateBatteryData(BatteryData data) {
        MonitoringProperties.Thresholds threshold = properties.getThresholds();
        LocalDateTime time = data.getCollectTime();
        Long deviceId = data.getDeviceId();

        if (data.getTemperature().compareTo(threshold.getTemperatureWarning()) >= 0) {
            boolean critical = data.getTemperature().compareTo(threshold.getTemperatureCritical()) >= 0;
            raiseOrUpdate(deviceId, "HIGH_TEMPERATURE", critical ? "CRITICAL" : "WARNING",
                    critical ? "电池温度严重超限，请立即检查散热与负载" : "电池温度超过预警阈值",
                    critical ? threshold.getTemperatureCritical() : threshold.getTemperatureWarning(),
                    data.getTemperature(), time);
        }
        if (data.getVoltage().compareTo(threshold.getVoltageHigh()) >= 0) {
            raiseOrUpdate(deviceId, "VOLTAGE_ABNORMAL", "CRITICAL", "电池电压超过上限阈值",
                    threshold.getVoltageHigh(), data.getVoltage(), time);
        } else if (data.getVoltage().compareTo(threshold.getVoltageLow()) <= 0) {
            raiseOrUpdate(deviceId, "VOLTAGE_ABNORMAL", "CRITICAL", "电池电压低于下限阈值",
                    threshold.getVoltageLow(), data.getVoltage(), time);
        }
        if (data.getSoc().compareTo(threshold.getSocLow()) <= 0) {
            raiseOrUpdate(deviceId, "LOW_SOC", "WARNING", "电池剩余电量 SOC 过低",
                    threshold.getSocLow(), data.getSoc(), time);
        }
        if (data.getSoh().compareTo(threshold.getSohLow()) <= 0) {
            raiseOrUpdate(deviceId, "LOW_SOH", "CRITICAL", "电池健康度 SOH 低于寿命评估终点",
                    threshold.getSohLow(), data.getSoh(), time);
        }
    }

    @Transactional
    public void checkDeviceStatus(EnergyDevice device) {
        if ("OFFLINE".equals(device.getStatus())) {
            raiseOrUpdate(device.getId(), "DEVICE_OFFLINE", "WARNING", "设备离线，已停止生成正常运行数据",
                    null, null, LocalDateTime.now());
        } else if ("FAULT".equals(device.getStatus())) {
            raiseOrUpdate(device.getId(), "DEVICE_FAULT", "CRITICAL", "设备处于故障状态，请安排检修",
                    null, null, LocalDateTime.now());
        } else if ("ONLINE".equals(device.getStatus())) {
            alarmRecordMapper.autoResolveDeviceStatusAlarms(device.getId(), "设备恢复在线，系统自动关闭", LocalDateTime.now());
        }
    }

    @Transactional
    public AlarmRecord raiseOrUpdate(Long deviceId, String alarmType, String alarmLevel, String message,
                                     BigDecimal thresholdValue, BigDecimal actualValue, LocalDateTime occurredAt) {
        AlarmRecord openAlarm = alarmRecordMapper.selectOpenForUpdate(deviceId, alarmType);
        if (openAlarm == null) {
            AlarmRecord alarm = new AlarmRecord();
            alarm.setDeviceId(deviceId);
            alarm.setAlarmType(alarmType);
            alarm.setAlarmLevel(alarmLevel);
            alarm.setAlarmStatus("PENDING");
            alarm.setMessage(message);
            alarm.setThresholdValue(thresholdValue);
            alarm.setActualValue(actualValue);
            alarm.setFirstTriggeredAt(occurredAt);
            alarm.setLastTriggeredAt(occurredAt);
            alarm.setTriggerCount(1);
            alarmRecordMapper.insert(alarm);
            return alarm;
        }

        openAlarm.setLastTriggeredAt(occurredAt);
        openAlarm.setTriggerCount((openAlarm.getTriggerCount() == null ? 0 : openAlarm.getTriggerCount()) + 1);
        openAlarm.setMessage(message);
        openAlarm.setThresholdValue(thresholdValue);
        openAlarm.setActualValue(actualValue);
        if (severity(alarmLevel) > severity(openAlarm.getAlarmLevel())) {
            openAlarm.setAlarmLevel(alarmLevel);
        }
        alarmRecordMapper.updateById(openAlarm);
        return openAlarm;
    }

    public PageResult<AlarmVO> page(long pageNum, long pageSize, Long deviceId, Long stationId, String alarmType,
                                    String alarmLevel, String alarmStatus, String keyword) {
        IPage<AlarmVO> page = alarmRecordMapper.selectAlarmPage(new Page<>(pageNum, pageSize),
                deviceId, stationId, alarmType, alarmLevel, alarmStatus, keyword);
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public AlarmVO detail(Long id) {
        AlarmVO vo = alarmRecordMapper.selectAlarmVoById(id);
        if (vo == null) {
            throw BusinessException.notFound("告警记录不存在");
        }
        return vo;
    }

    public AlarmStatisticsVO statistics() {
        AlarmStatisticsVO statistics = alarmRecordMapper.selectStatistics();
        return statistics == null ? new AlarmStatisticsVO(0, 0, 0, 0, 0, 0, 0, 0) : statistics;
    }

    public List<AlarmVO> recent(int limit) {
        return alarmRecordMapper.selectRecent(limit);
    }

    @Transactional
    public AlarmVO handle(Long id, AlarmHandleRequest request, Long handlerId) {
        AlarmRecord alarm = alarmRecordMapper.selectById(id);
        if (alarm == null) {
            throw BusinessException.notFound("告警记录不存在");
        }
        if (!"PENDING".equals(alarm.getAlarmStatus()) && !"PROCESSING".equals(alarm.getAlarmStatus())) {
            throw BusinessException.conflict("该告警已关闭，不能重复处理");
        }
        alarm.setAlarmStatus(request.alarmStatus());
        alarm.setHandledBy(handlerId);
        alarm.setHandleNote(request.note() == null || request.note().isBlank() ? "运维人员已处理" : request.note().trim());
        alarm.setHandledAt(LocalDateTime.now());
        alarmRecordMapper.updateById(alarm);
        return detail(id);
    }

    @Transactional
    public void markProcessing(Long alarmId) {
        if (alarmId == null) {
            return;
        }
        AlarmRecord alarm = alarmRecordMapper.selectById(alarmId);
        if (alarm != null && "PENDING".equals(alarm.getAlarmStatus())) {
            alarm.setAlarmStatus("PROCESSING");
            alarmRecordMapper.updateById(alarm);
        }
    }

    @Transactional
    public void resolveLinkedAlarm(Long alarmId, Long operatorId, String note) {
        if (alarmId == null) {
            return;
        }
        AlarmRecord alarm = alarmRecordMapper.selectById(alarmId);
        if (alarm != null && ("PENDING".equals(alarm.getAlarmStatus()) || "PROCESSING".equals(alarm.getAlarmStatus()))) {
            alarm.setAlarmStatus("RESOLVED");
            alarm.setHandledBy(operatorId);
            alarm.setHandleNote(note == null || note.isBlank() ? "关联运维工单已完成" : note);
            alarm.setHandledAt(LocalDateTime.now());
            alarmRecordMapper.updateById(alarm);
        }
    }

    private int severity(String level) {
        if ("CRITICAL".equals(level)) {
            return 3;
        }
        if ("WARNING".equals(level)) {
            return 2;
        }
        return 1;
    }
}
