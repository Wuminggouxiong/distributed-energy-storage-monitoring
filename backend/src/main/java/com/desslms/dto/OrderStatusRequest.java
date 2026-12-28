package com.desslms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrderStatusRequest(
        @NotBlank(message = "工单状态不能为空")
        @Pattern(regexp = "PENDING|PROCESSING|COMPLETED|CANCELLED", message = "工单状态不合法") String status,
        @Size(max = 500, message = "说明不能超过500个字符") String note
) {
}
