package com.desslms.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AssessmentVO(
        Long id,
        Long deviceId,
        BigDecimal ratedCapacityAh,
        BigDecimal actualCapacityAh,
        BigDecimal soh,
        BigDecimal cycleCount,
        String modelName,
        BigDecimal fittedIntercept,
        BigDecimal fittedSlope,
        BigDecimal fitRSquared,
        BigDecimal predictedEndCycle,
        BigDecimal rulCycles,
        BigDecimal rulDays,
        String predictionStatus,
        String note,
        LocalDateTime assessedAt
) {
}
