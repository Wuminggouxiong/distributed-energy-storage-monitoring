package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.service.MonitoringService;
import com.desslms.simulation.SimulationRuntime;
import com.desslms.vo.BatteryDataVO;
import com.desslms.vo.DeviceMonitorVO;
import com.desslms.vo.FaultInjectionVO;
import com.desslms.vo.SimulationStatusVO;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/monitoring")
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final SimulationRuntime runtime;

    public MonitoringController(MonitoringService monitoringService, SimulationRuntime runtime) {
        this.monitoringService = monitoringService;
        this.runtime = runtime;
    }

    @GetMapping("/overview")
    public ApiResponse<List<DeviceMonitorVO>> overview(@RequestParam(required = false) Long stationId,
                                                       @RequestParam(required = false) String deviceType) {
        return ApiResponse.success(monitoringService.overview(stationId, deviceType));
    }

    @GetMapping("/devices/{deviceId}/latest")
    public ApiResponse<BatteryDataVO> latest(@PathVariable Long deviceId) {
        return ApiResponse.success(monitoringService.latest(deviceId));
    }

    @GetMapping("/devices/{deviceId}/history")
    public ApiResponse<List<BatteryDataVO>> history(
            @PathVariable Long deviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(monitoringService.history(deviceId, startTime, endTime, limit));
    }

    @GetMapping("/simulation/status")
    public ApiResponse<SimulationStatusVO> status() {
        return ApiResponse.success(monitoringService.simulationStatus());
    }

    @PostMapping("/simulation/start")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SimulationStatusVO> start() {
        runtime.start();
        return ApiResponse.success(monitoringService.simulationStatus());
    }

    @PostMapping("/simulation/stop")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SimulationStatusVO> stop() {
        runtime.stop();
        return ApiResponse.success(monitoringService.simulationStatus());
    }

    @PostMapping("/simulation/collect")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<Map<String, Object>> collectNow() {
        int count = monitoringService.collectOnce();
        return ApiResponse.success(Map.of("collected", count, "status", monitoringService.simulationStatus()));
    }

    @PostMapping("/simulation/anomaly/{deviceId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<FaultInjectionVO> injectAnomaly(@PathVariable Long deviceId,
                                                       @RequestParam(defaultValue = "HIGH_TEMPERATURE") String faultType) {
        return ApiResponse.success(monitoringService.injectFault(deviceId, faultType));
    }
}
