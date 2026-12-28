package com.desslms.dto;

import jakarta.validation.constraints.NotNull;

public record OrderAssignRequest(
        @NotNull(message = "运维人员不能为空") Long assigneeId
) {
}
