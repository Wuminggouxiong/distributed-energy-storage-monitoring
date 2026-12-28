package com.desslms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("energy_device")
public class EnergyDevice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long stationId;
    private String deviceCode;
    private String deviceName;
    private String deviceType;
    private String model;
    private BigDecimal ratedCapacity;
    private LocalDate commissionedAt;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
