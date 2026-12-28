package com.desslms.vo;

import java.time.LocalDateTime;

public record SimulationStatusVO(
        boolean running,
        long intervalMs,
        long tickCount,
        LocalDateTime lastCollectTime
) {
}
