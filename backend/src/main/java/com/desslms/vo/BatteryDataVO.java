package com.desslms.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BatteryDataVO(
        Long id,
        Long deviceId,
        BigDecimal voltage,
        BigDecimal current,
        BigDecimal temperature,
        BigDecimal soc,
        BigDecimal soh,
        BigDecimal power,
        BigDecimal cycleCount,
        LocalDateTime collectTime
) {
}
