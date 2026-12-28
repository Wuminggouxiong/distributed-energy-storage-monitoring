package com.desslms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("maintenance_order")
public class MaintenanceOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long deviceId;
    private Long alarmId;
    private String title;
    private String description;
    private String status;
    private String priority;
    private Long assigneeId;
    private Long createdBy;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
