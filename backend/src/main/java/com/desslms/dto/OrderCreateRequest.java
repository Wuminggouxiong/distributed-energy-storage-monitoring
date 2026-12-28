package com.desslms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderCreateRequest(
        @NotNull(message = "关联设备不能为空") Long deviceId,
        Long alarmId,
        @NotBlank(message = "工单标题不能为空") @Size(max = 128, message = "工单标题不能超过128个字符") String title,
        @NotBlank(message = "问题描述不能为空") @Size(max = 1000, message = "问题描述不能超过1000个字符") String description,
        @NotBlank(message = "优先级不能为空") @Pattern(regexp = "LOW|MEDIUM|HIGH|URGENT", message = "优先级不合法") String priority,
        Long assigneeId
) {
}
