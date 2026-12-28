package com.desslms.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@Data
@ConfigurationProperties(prefix = "monitoring")
public class MonitoringProperties {

    private boolean enabled = true;
    private long intervalMs = 5000;
    private long initialDelayMs = 8000;
    private int assessmentEveryTicks = 12;
    private int historyDefaultHours = 24;
    private Thresholds thresholds = new Thresholds();

    @Data
    public static class Thresholds {
        private BigDecimal temperatureWarning = new BigDecimal("45.0");
        private BigDecimal temperatureCritical = new BigDecimal("55.0");
        private BigDecimal voltageLow = new BigDecimal("42.0");
        private BigDecimal voltageHigh = new BigDecimal("60.0");
        private BigDecimal socLow = new BigDecimal("15.0");
        private BigDecimal sohLow = new BigDecimal("80.0");
    }
}
