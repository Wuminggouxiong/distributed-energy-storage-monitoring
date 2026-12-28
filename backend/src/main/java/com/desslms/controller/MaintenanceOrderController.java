package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.common.PageResult;
import com.desslms.dto.MaintenanceRecordRequest;
import com.desslms.dto.OrderAssignRequest;
import com.desslms.dto.OrderCreateRequest;
import com.desslms.dto.OrderStatusRequest;
import com.desslms.security.LoginUser;
import com.desslms.service.MaintenanceOrderService;
import com.desslms.vo.MaintenanceOrderVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class MaintenanceOrderController {

    private final MaintenanceOrderService orderService;

    public MaintenanceOrderController(MaintenanceOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<PageResult<MaintenanceOrderVO>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) Long assigneeId) {
        return ApiResponse.success(orderService.page(pageNum, pageSize, keyword, status, priority, deviceId, assigneeId));
    }

    @GetMapping("/{id}")
    public ApiResponse<MaintenanceOrderVO> detail(@PathVariable Long id) {
        return ApiResponse.success(orderService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<MaintenanceOrderVO> create(@Valid @RequestBody OrderCreateRequest request,
                                                  @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(orderService.create(request, loginUser.userId()));
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<MaintenanceOrderVO> assign(@PathVariable Long id, @Valid @RequestBody OrderAssignRequest request,
                                                  @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(orderService.assign(id, request, loginUser));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<MaintenanceOrderVO> updateStatus(@PathVariable Long id,
                                                        @Valid @RequestBody OrderStatusRequest request,
                                                        @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(orderService.updateStatus(id, request, loginUser));
    }

    @PostMapping("/{id}/records")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<MaintenanceOrderVO> addRecord(@PathVariable Long id,
                                                     @Valid @RequestBody MaintenanceRecordRequest request,
                                                     @AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(orderService.addRecord(id, request, loginUser));
    }
}
