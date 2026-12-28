package com.desslms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DeviceSaveRequest(
        @NotNull(message = "所属电站不能为空") Long stationId,
        @NotBlank(message = "设备编号不能为空") @Size(max = 64, message = "设备编号不能超过64个字符") String deviceCode,
        @NotBlank(message = "设备名称不能为空") @Size(max = 128, message = "设备名称不能超过128个字符") String deviceName,
        @NotBlank(message = "设备类型不能为空") @Pattern(regexp = "BATTERY|BMS|PCS", message = "设备类型不合法") String deviceType,
        @NotBlank(message = "设备型号不能为空") @Size(max = 128, message = "设备型号不能超过128个字符") String model,
        @DecimalMin(value = "0.01", message = "额定容量必须大于0") BigDecimal ratedCapacity,
        @NotNull(message = "投运时间不能为空") LocalDate commissionedAt,
        @NotBlank(message = "运行状态不能为空")
        @Pattern(regexp = "ONLINE|OFFLINE|FAULT|MAINTENANCE", message = "设备状态不合法") String status
) {
}
