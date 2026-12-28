package com.desslms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AlarmHandleRequest(
        @NotBlank(message = "处理结果不能为空")
        @Pattern(regexp = "RESOLVED|IGNORED", message = "处理结果只能为 RESOLVED 或 IGNORED") String alarmStatus,
        @Size(max = 500, message = "处理说明不能超过500个字符") String note
) {
}
