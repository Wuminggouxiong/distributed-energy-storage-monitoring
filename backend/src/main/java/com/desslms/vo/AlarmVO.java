package com.desslms.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlarmVO(
        Long id,
        Long deviceId,
        String deviceCode,
        String deviceName,
        Long stationId,
        String stationName,
        String alarmType,
        String alarmLevel,
        String alarmStatus,
        String message,
        BigDecimal thresholdValue,
        BigDecimal actualValue,
        LocalDateTime firstTriggeredAt,
        LocalDateTime lastTriggeredAt,
        Integer triggerCount,
        Long handledBy,
        String handlerName,
        String handleNote,
        LocalDateTime handledAt
) {
}
