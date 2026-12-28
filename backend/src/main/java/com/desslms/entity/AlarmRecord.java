package com.desslms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("alarm_record")
public class AlarmRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private String alarmType;
    private String alarmLevel;
    private String alarmStatus;
    private String message;
    private BigDecimal thresholdValue;
    private BigDecimal actualValue;
    private LocalDateTime firstTriggeredAt;
    private LocalDateTime lastTriggeredAt;
    private Integer triggerCount;
    private Long handledBy;
    private String handleNote;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
