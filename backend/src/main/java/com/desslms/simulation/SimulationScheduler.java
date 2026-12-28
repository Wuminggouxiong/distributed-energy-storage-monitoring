package com.desslms.simulation;

import com.desslms.service.MonitoringService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SimulationScheduler {

    private final SimulationRuntime runtime;
    private final MonitoringService monitoringService;

    public SimulationScheduler(SimulationRuntime runtime, MonitoringService monitoringService) {
        this.runtime = runtime;
        this.monitoringService = monitoringService;
    }

    @Scheduled(fixedDelayString = "${monitoring.interval-ms:5000}",
            initialDelayString = "${monitoring.initial-delay-ms:8000}")
    public void scheduledCollect() {
        if (runtime.isRunning()) {
            monitoringService.collectOnce();
        }
    }
}
