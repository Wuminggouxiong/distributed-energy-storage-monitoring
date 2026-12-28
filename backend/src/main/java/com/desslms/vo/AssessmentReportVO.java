package com.desslms.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AssessmentReportVO(
        DeviceVO device,
        BigDecimal currentSoh,
        BigDecimal actualCapacityAh,
        BigDecimal ratedCapacityAh,
        BigDecimal currentCycleCount,
        List<AssessmentVO> history,
        BigDecimal predictedEndCycle,
        BigDecimal rulCycles,
        BigDecimal rulDays,
        BigDecimal averageDailyCycles,
        String predictionStatus,
        String modelName,
        String modelDescription,
        boolean estimate,
        LocalDateTime evaluatedAt
) {
}
