package com.desslms.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record StationVO(
        Long id,
        String stationName,
        String stationCode,
        String region,
        String address,
        BigDecimal installedCapacityMw,
        LocalDate commissionDate,
        String status,
        Integer deviceCount,
        Integer onlineDeviceCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
