package com.desslms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("battery_data")
public class BatteryData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private BigDecimal voltage;
    private BigDecimal currentValue;
    private BigDecimal temperature;
    private BigDecimal soc;
    private BigDecimal soh;
    private BigDecimal power;
    private BigDecimal cycleCount;
    private LocalDateTime collectTime;
}
