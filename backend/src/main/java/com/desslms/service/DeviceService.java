package com.desslms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.desslms.common.BusinessException;
import com.desslms.common.PageResult;
import com.desslms.dto.DeviceSaveRequest;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import com.desslms.entity.Station;
import com.desslms.mapper.AlarmRecordMapper;
import com.desslms.mapper.BatteryDataMapper;
import com.desslms.mapper.DeviceMapper;
import com.desslms.mapper.MaintenanceOrderMapper;
import com.desslms.mapper.StationMapper;
import com.desslms.vo.BatteryDataVO;
import com.desslms.vo.DeviceVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final StationMapper stationMapper;
    private final BatteryDataMapper batteryDataMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final MaintenanceOrderMapper maintenanceOrderMapper;
    private final AlarmService alarmService;

    public DeviceService(DeviceMapper deviceMapper, StationMapper stationMapper, BatteryDataMapper batteryDataMapper,
                         AlarmRecordMapper alarmRecordMapper, MaintenanceOrderMapper maintenanceOrderMapper,
                         AlarmService alarmService) {
        this.deviceMapper = deviceMapper;
        this.stationMapper = stationMapper;
        this.batteryDataMapper = batteryDataMapper;
        this.alarmRecordMapper = alarmRecordMapper;
        this.maintenanceOrderMapper = maintenanceOrderMapper;
        this.alarmService = alarmService;
    }

    public PageResult<DeviceVO> page(long pageNum, long pageSize, String keyword, Long stationId,
                                     String deviceType, String status) {
        IPage<DeviceVO> page = deviceMapper.selectDevicePage(new Page<>(pageNum, pageSize),
                keyword, stationId, deviceType, status);
        List<DeviceVO> records = page.getRecords().stream().map(this::withLatest).toList();
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public DeviceVO detail(Long id) {
        DeviceVO vo = deviceMapper.selectDeviceVoById(id);
        if (vo == null) {
            throw BusinessException.notFound("设备不存在");
        }
        return withLatest(vo);
    }

    public List<DeviceVO> listAll(Long stationId, String deviceType) {
        return deviceMapper.selectDeviceVoList(stationId, deviceType).stream().map(this::withLatest).toList();
    }

    @Transactional
    public DeviceVO create(DeviceSaveRequest request) {
        requireStation(request.stationId());
        validateCapacity(request);
        EnergyDevice device = new EnergyDevice();
        copy(request, device);
        deviceMapper.insert(device);
        if ("OFFLINE".equals(device.getStatus()) || "FAULT".equals(device.getStatus())) {
            alarmService.checkDeviceStatus(device);
        }
        return detail(device.getId());
    }

    @Transactional
    public DeviceVO update(Long id, DeviceSaveRequest request) {
        EnergyDevice existing = requireDevice(id);
        requireStation(request.stationId());
        validateCapacity(request);
        String previousStatus = existing.getStatus();
        copy(request, existing);
        deviceMapper.updateById(existing);
        if (!previousStatus.equals(existing.getStatus())) {
            alarmService.checkDeviceStatus(existing);
        }
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        requireDevice(id);
        if (alarmRecordMapper.countOpenByDeviceId(id) > 0) {
            throw BusinessException.conflict("该设备存在未关闭告警，不能删除");
        }
        if (maintenanceOrderMapper.countActiveByDeviceId(id) > 0) {
            throw BusinessException.conflict("该设备存在未完成运维工单，不能删除");
        }
        deviceMapper.deleteById(id);
    }

    @Transactional
    public DeviceVO updateStatus(Long id, String status) {
        EnergyDevice device = requireDevice(id);
        if (!status.equals(device.getStatus())) {
            deviceMapper.updateStatus(id, status);
            device.setStatus(status);
            alarmService.checkDeviceStatus(device);
        }
        return detail(id);
    }

    public EnergyDevice requireDevice(Long id) {
        EnergyDevice device = deviceMapper.selectById(id);
        if (device == null) {
            throw BusinessException.notFound("设备不存在");
        }
        return device;
    }

    private DeviceVO withLatest(DeviceVO vo) {
        if (!"BATTERY".equals(vo.getDeviceType())) {
            return vo;
        }
        BatteryData latest = batteryDataMapper.selectLatestByDeviceId(vo.getId());
        BatteryDataVO latestVo = ViewMapper.batteryData(latest);
        vo.setLatestData(latestVo);
        return vo;
    }

    private void requireStation(Long stationId) {
        Station station = stationMapper.selectById(stationId);
        if (station == null) {
            throw BusinessException.badRequest("所属电站不存在");
        }
    }

    private void validateCapacity(DeviceSaveRequest request) {
        if ("BATTERY".equals(request.deviceType())
                && (request.ratedCapacity() == null || request.ratedCapacity().compareTo(BigDecimal.ZERO) <= 0)) {
            throw BusinessException.badRequest("电池组必须填写大于0的额定容量（Ah）");
        }
    }

    private void copy(DeviceSaveRequest request, EnergyDevice device) {
        device.setStationId(request.stationId());
        device.setDeviceCode(request.deviceCode().trim());
        device.setDeviceName(request.deviceName().trim());
        device.setDeviceType(request.deviceType());
        device.setModel(request.model().trim());
        device.setRatedCapacity(request.ratedCapacity());
        device.setCommissionedAt(request.commissionedAt());
        device.setStatus(request.status());
    }
}
