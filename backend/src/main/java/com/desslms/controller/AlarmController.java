package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.common.PageResult;
import com.desslms.dto.AlarmHandleRequest;
import com.desslms.security.LoginUser;
import com.desslms.service.AlarmService;
import com.desslms.vo.AlarmStatisticsVO;
import com.desslms.vo.AlarmVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alarms")
public class AlarmController {

    private final AlarmService alarmService;

    public AlarmController(AlarmService alarmService) {
        this.alarmService = alarmService;
    }

    @GetMapping
    public ApiResponse<PageResult<AlarmVO>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) Long stationId,
            @RequestParam(required = false) String alarmType,
            @RequestParam(required = false) String alarmLevel,
            @RequestParam(required = false) String alarmStatus,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.success(alarmService.page(pageNum, pageSize, deviceId, stationId,
                alarmType, alarmLevel, alarmStatus, keyword));
    }

    @GetMapping("/statistics")
    public ApiResponse<AlarmStatisticsVO> statistics() {
        return ApiResponse.success(alarmService.statistics());
    }

    @GetMapping("/{id}")
    public ApiResponse<AlarmVO> detail(@PathVariable Long id) {
        return ApiResponse.success(alarmService.detail(id));
    }

    @PutMapping("/{id}/handle")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<AlarmVO> handle(@PathVariable Long id, @Valid @RequestBody AlarmHandleRequest request,
                                       @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(alarmService.handle(id, request, loginUser.userId()));
    }
}
