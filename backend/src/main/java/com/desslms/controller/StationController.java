package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.common.PageResult;
import com.desslms.dto.StationSaveRequest;
import com.desslms.service.StationService;
import com.desslms.vo.DeviceVO;
import com.desslms.vo.StationVO;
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

import java.util.List;

@RestController
@RequestMapping("/api/stations")
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @GetMapping
    public ApiResponse<PageResult<StationVO>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(stationService.page(pageNum, pageSize, keyword, region, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<StationVO> detail(@PathVariable Long id) {
        return ApiResponse.success(stationService.detail(id));
    }

    @GetMapping("/{id}/devices")
    public ApiResponse<List<DeviceVO>> devices(@PathVariable Long id) {
        return ApiResponse.success(stationService.devices(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<StationVO> create(@Valid @RequestBody StationSaveRequest request) {
        return ApiResponse.success(stationService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<StationVO> update(@PathVariable Long id, @Valid @RequestBody StationSaveRequest request) {
        return ApiResponse.success(stationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        stationService.delete(id);
        return ApiResponse.success();
    }
}
