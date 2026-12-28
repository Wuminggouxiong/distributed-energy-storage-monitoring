package com.desslms.vo;

import java.time.LocalDateTime;

public record MaintenanceRecordVO(
        Long id,
        Long orderId,
        Long operatorId,
        String operatorName,
        String actionType,
        String content,
        LocalDateTime createdAt
) {
}
