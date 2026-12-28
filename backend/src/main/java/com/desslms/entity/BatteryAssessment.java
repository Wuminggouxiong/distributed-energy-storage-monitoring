package com.desslms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("battery_assessment")
public class BatteryAssessment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private BigDecimal ratedCapacityAh;
    private BigDecimal actualCapacityAh;
    private BigDecimal soh;
    private BigDecimal cycleCount;
    private String modelName;
    private BigDecimal fittedIntercept;
    private BigDecimal fittedSlope;
    private BigDecimal fitRSquared;
    private BigDecimal predictedEndCycle;
    private BigDecimal rulCycles;
    private BigDecimal rulDays;
    private String predictionStatus;
    private String note;
    private LocalDateTime assessedAt;
}
