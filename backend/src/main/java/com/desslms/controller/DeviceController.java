package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.common.PageResult;
import com.desslms.dto.DeviceSaveRequest;
import com.desslms.dto.DeviceStatusRequest;
import com.desslms.service.DeviceService;
import com.desslms.vo.DeviceVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    public ApiResponse<PageResult<DeviceVO>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long stationId,
            @RequestParam(required = false) String deviceType,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(deviceService.page(pageNum, pageSize, keyword, stationId, deviceType, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<DeviceVO> detail(@PathVariable Long id) {
        return ApiResponse.success(deviceService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DeviceVO> create(@Valid @RequestBody DeviceSaveRequest request) {
        return ApiResponse.success(deviceService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DeviceVO> update(@PathVariable Long id, @Valid @RequestBody DeviceSaveRequest request) {
        return ApiResponse.success(deviceService.update(id, request));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<DeviceVO> updateStatus(@PathVariable Long id, @Valid @RequestBody DeviceStatusRequest request) {
        return ApiResponse.success(deviceService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return ApiResponse.success();
    }
}
