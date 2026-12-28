package com.desslms.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceVO {
    private Long id;
    private Long stationId;
    private String stationName;
    private String deviceCode;
    private String deviceName;
    private String deviceType;
    private String model;
    private BigDecimal ratedCapacity;
    private LocalDate commissionedAt;
    private String status;
    private BatteryDataVO latestData;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
