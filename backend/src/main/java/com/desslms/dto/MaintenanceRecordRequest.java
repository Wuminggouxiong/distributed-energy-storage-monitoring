package com.desslms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MaintenanceRecordRequest(
        @NotBlank(message = "处理动作不能为空") @Size(max = 32, message = "处理动作不能超过32个字符") String actionType,
        @NotBlank(message = "处理内容不能为空") @Size(max = 1000, message = "处理内容不能超过1000个字符") String content
) {
}
