package com.desslms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StationSaveRequest(
        @NotBlank(message = "电站名称不能为空") @Size(max = 128, message = "电站名称不能超过128个字符") String stationName,
        @NotBlank(message = "电站编号不能为空") @Size(max = 64, message = "电站编号不能超过64个字符") String stationCode,
        @NotBlank(message = "所在地区不能为空") @Size(max = 64, message = "地区不能超过64个字符") String region,
        @NotBlank(message = "详细地址不能为空") @Size(max = 255, message = "地址不能超过255个字符") String address,
        @NotNull(message = "装机容量不能为空") @DecimalMin(value = "0.01", message = "装机容量必须大于0") BigDecimal installedCapacityMw,
        @NotNull(message = "建设时间不能为空") LocalDate commissionDate,
        @NotBlank(message = "运行状态不能为空") @Pattern(regexp = "RUNNING|MAINTENANCE|OFFLINE", message = "电站状态不合法") String status
) {
}
