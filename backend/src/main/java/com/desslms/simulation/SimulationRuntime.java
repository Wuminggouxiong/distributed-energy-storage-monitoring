package com.desslms.simulation;

import com.desslms.config.MonitoringProperties;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class SimulationRuntime {

    private final AtomicBoolean running;
    private final AtomicLong ticks = new AtomicLong();
    private volatile LocalDateTime lastCollectTime;

    public SimulationRuntime(MonitoringProperties properties) {
        this.running = new AtomicBoolean(properties.isEnabled());
    }

    public boolean isRunning() {
        return running.get();
    }

    public void start() {
        running.set(true);
    }

    public void stop() {
        running.set(false);
    }

    public long incrementTick() {
        return ticks.incrementAndGet();
    }

    public long getTicks() {
        return ticks.get();
    }

    public LocalDateTime getLastCollectTime() {
        return lastCollectTime;
    }

    public void markCollected(LocalDateTime time) {
        this.lastCollectTime = time;
    }
}
