package com.desslms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.desslms.entity.AlarmRecord;
import com.desslms.entity.EnergyDevice;
import com.desslms.mapper.AlarmRecordMapper;
import com.desslms.mapper.BatteryDataMapper;
import com.desslms.mapper.DeviceMapper;
import com.desslms.mapper.StationMapper;
import com.desslms.vo.DashboardOverviewVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class DashboardService {

    private final StationMapper stationMapper;
    private final DeviceMapper deviceMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final BatteryDataMapper batteryDataMapper;

    public DashboardService(StationMapper stationMapper, DeviceMapper deviceMapper,
                            AlarmRecordMapper alarmRecordMapper, BatteryDataMapper batteryDataMapper) {
        this.stationMapper = stationMapper;
        this.deviceMapper = deviceMapper;
        this.alarmRecordMapper = alarmRecordMapper;
        this.batteryDataMapper = batteryDataMapper;
    }

    public DashboardOverviewVO overview() {
        long stationTotal = stationMapper.selectCount(null);
        long deviceTotal = deviceMapper.selectCount(null);
        long online = deviceMapper.selectCount(new LambdaQueryWrapper<EnergyDevice>().eq(EnergyDevice::getStatus, "ONLINE"));
        long fault = deviceMapper.selectCount(new LambdaQueryWrapper<EnergyDevice>().eq(EnergyDevice::getStatus, "FAULT"));
        long pendingAlarm = alarmRecordMapper.selectCount(new LambdaQueryWrapper<AlarmRecord>()
                .eq(AlarmRecord::getAlarmStatus, "PENDING"));
        BigDecimal averageSoh = batteryDataMapper.selectAverageLatestSoh();
        return new DashboardOverviewVO(
                stationTotal,
                deviceTotal,
                online,
                fault,
                pendingAlarm,
                averageSoh == null ? BigDecimal.ZERO : averageSoh,
                stationMapper.selectStatusDistribution(),
                alarmRecordMapper.selectRecent(6),
                batteryDataMapper.selectHealthRanking(6)
        );
    }
}
