package com.desslms.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaintenanceOrderVO {
    private Long id;
    private String orderNo;
    private Long deviceId;
    private String deviceCode;
    private String deviceName;
    private String stationName;
    private Long alarmId;
    private String title;
    private String description;
    private String status;
    private String priority;
    private Long assigneeId;
    private String assigneeName;
    private Long createdBy;
    private String creatorName;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<MaintenanceRecordVO> records;
}
