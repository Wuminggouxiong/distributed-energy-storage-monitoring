package com.desslms.vo;

public record DeviceMonitorVO(
        Long deviceId,
        String deviceCode,
        String deviceName,
        Long stationId,
        String stationName,
        String deviceType,
        String deviceStatus,
        String model,
        BatteryDataVO latestData
) {
}
