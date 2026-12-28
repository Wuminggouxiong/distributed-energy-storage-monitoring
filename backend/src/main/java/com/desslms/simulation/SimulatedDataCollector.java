package com.desslms.simulation;

import com.desslms.common.BusinessException;
import com.desslms.config.MonitoringProperties;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Component
public class SimulatedDataCollector implements SimulationDataCollector {

    private final SimulationStateStore stateStore;
    private final MonitoringProperties properties;

    public SimulatedDataCollector(SimulationStateStore stateStore, MonitoringProperties properties) {
        this.stateStore = stateStore;
        this.properties = properties;
    }

    @Override
    public BatteryData collect(EnergyDevice device) {
        SimulationStateStore.DeviceState state = stateStore.get(device);
        synchronized (state) {
            state.tick++;
            PendingFault pending = pendingFaults.remove(device.getId());
            if (pending != null) {
                state.forcedFault = pending.type();
                state.faultTicksRemaining = pending.ticks();
            }
            double rated = state.ratedCapacityAh;
            double scaleFactor = 6.0;
            double intervalSeconds = properties.getIntervalMs() / 1000.0;

            if (state.soc >= 92.0) {
                state.charging = false;
            } else if (state.soc <= 20.0) {
                state.charging = true;
            }
            double amplitude = 96.0 + 20.0 * Math.sin(state.tick * 0.31 + device.getId() * 0.7);
            state.currentValue = state.charging ? -amplitude : amplitude;
            double socDelta = (-state.currentValue * intervalSeconds / 3600.0 / rated) * scaleFactor * 100.0;
            state.soc = clamp(state.soc + socDelta, 5.0, 98.0);

            double cycleDelta = Math.abs(state.currentValue) * intervalSeconds / 3600.0 / rated * scaleFactor;
            state.cycleCount += cycleDelta;
            state.actualCapacityAh -= cycleDelta * rated * 0.00008;

            double targetTemperature = 27.0 + Math.min(13.0, Math.abs(state.currentValue) * 0.09)
                    + 1.8 * Math.sin(state.tick * 0.17 + device.getId());
            state.temperature += (targetTemperature - state.temperature) * 0.28
                    + 0.08 * Math.sin(state.tick * 1.7 + device.getId());

            String activeFault = state.forcedFault;
            if (state.faultTicksRemaining > 0) {
                state.faultTicksRemaining--;
                if (state.faultTicksRemaining == 0) {
                    state.forcedFault = null;
                }
            } else {
                activeFault = null;
            }
            if ("HIGH_TEMPERATURE".equals(activeFault)) {
                state.temperature = Math.max(state.temperature,
                        properties.getThresholds().getTemperatureCritical().doubleValue() + 4.0);
            } else if ("LOW_SOC".equals(activeFault)) {
                state.soc = Math.min(state.soc, properties.getThresholds().getSocLow().doubleValue() - 4.0);
            } else if ("LOW_SOH".equals(activeFault)) {
                state.actualCapacityAh = Math.min(state.actualCapacityAh,
                        rated * (properties.getThresholds().getSohLow().doubleValue() - 3.0) / 100.0);
            }

            double voltage = 51.2 + (state.soc - 50.0) * 0.065 - state.currentValue * 0.006
                    + 0.08 * Math.sin(state.tick * 0.43 + device.getId());
            double measuredSoh = state.actualCapacityAh / rated * 100.0
                    + 0.02 * Math.sin(state.tick * 0.23 + device.getId());
            double power = Math.abs(voltage * state.currentValue) / 1000.0;

            BatteryData data = new BatteryData();
            data.setDeviceId(device.getId());
            data.setVoltage(decimal(voltage));
            data.setCurrentValue(decimal(state.currentValue));
            data.setTemperature(decimal(state.temperature));
            data.setSoc(decimal(state.soc));
            data.setSoh(decimal(measuredSoh));
            data.setPower(decimal(power));
            data.setCycleCount(decimal(state.cycleCount));
            data.setCollectTime(LocalDateTime.now());
            return data;
        }
    }

    @Override
    public BigDecimal measureActualCapacity(EnergyDevice device, BigDecimal currentCycleCount) {
        SimulationStateStore.DeviceState state = stateStore.get(device);
        synchronized (state) {
            if (currentCycleCount != null) {
                double reportedCycle = currentCycleCount.doubleValue();
                if (reportedCycle > state.cycleCount) {
                    double extraCycles = reportedCycle - state.cycleCount;
                    state.actualCapacityAh -= extraCycles * state.ratedCapacityAh * 0.00008;
                    state.cycleCount = reportedCycle;
                }
            }
            return BigDecimal.valueOf(state.actualCapacityAh).setScale(4, RoundingMode.HALF_UP);
        }
    }

    @Override
    public void injectFault(Long deviceId, String faultType, int ticks) {
        if (!"HIGH_TEMPERATURE".equals(faultType) && !"LOW_SOC".equals(faultType) && !"LOW_SOH".equals(faultType)) {
            throw BusinessException.badRequest("不支持的模拟异常类型");
        }
        // The state is created on the next collection; injection is stored separately until then.
        pendingFaults.put(deviceId, new PendingFault(faultType, Math.max(1, ticks)));
    }

    private final java.util.Map<Long, PendingFault> pendingFaults = new java.util.concurrent.ConcurrentHashMap<>();

    private record PendingFault(String type, int ticks) {
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP);
    }
}
