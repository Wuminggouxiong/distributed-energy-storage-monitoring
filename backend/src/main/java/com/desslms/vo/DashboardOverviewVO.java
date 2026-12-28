package com.desslms.vo;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOverviewVO(
        long stationTotal,
        long deviceTotal,
        long onlineDeviceCount,
        long faultDeviceCount,
        long pendingAlarmCount,
        BigDecimal averageSoh,
        List<StationStatusItem> stationStatusDistribution,
        List<AlarmVO> recentAlarms,
        List<HealthRankItem> healthRanking
) {
    public record StationStatusItem(String status, long count) {
    }

    public record HealthRankItem(
            Long deviceId,
            String deviceCode,
            String deviceName,
            String stationName,
            String deviceStatus,
            BigDecimal soh
    ) {
    }
}
