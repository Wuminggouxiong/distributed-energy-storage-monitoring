package com.desslms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record DeviceStatusRequest(
        @NotBlank(message = "设备状态不能为空")
        @Pattern(regexp = "ONLINE|OFFLINE|FAULT|MAINTENANCE", message = "设备状态不合法") String status
) {
}
