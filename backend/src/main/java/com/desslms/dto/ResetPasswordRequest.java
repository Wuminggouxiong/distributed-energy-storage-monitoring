package com.desslms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "新密码不能为空") @Size(min = 6, max = 64, message = "新密码长度应为6-64位") String newPassword
) {
}
