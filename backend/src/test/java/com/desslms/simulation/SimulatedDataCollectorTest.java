package com.desslms.simulation;

import com.desslms.config.MonitoringProperties;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimulatedDataCollectorTest {

    @Test
    void switchesToDischargeAtUpperSocBoundary() {
        EnergyDevice device = battery(1L);
        SimulationStateStore.DeviceState state = baseState(92.5, 32, 300, 280, 96);
        state.charging = true;
        SimulatedDataCollector collector = collector(state, device);

        BatteryData data = collector.collect(device);

        assertThat(data.getCurrentValue()).isPositive();
        assertThat(data.getSoc()).isLessThan(java.math.BigDecimal.valueOf(92.5));
    }

    @Test
    void switchesToChargeAtLowerSocBoundary() {
        EnergyDevice device = battery(2L);
        SimulationStateStore.DeviceState state = baseState(19.5, 32, 300, 280, 96);
        state.charging = false;
        SimulatedDataCollector collector = collector(state, device);

        BatteryData data = collector.collect(device);

        assertThat(data.getCurrentValue()).isNegative();
        assertThat(data.getSoc()).isGreaterThan(java.math.BigDecimal.valueOf(19.5));
    }

    @Test
    void injectedHighTemperatureProducesCriticalSample() {
        EnergyDevice device = battery(3L);
        SimulationStateStore.DeviceState state = baseState(50, 30, 300, 280, 96);
        SimulatedDataCollector collector = collector(state, device);
        collector.injectFault(device.getId(), "HIGH_TEMPERATURE", 1);

        BatteryData data = collector.collect(device);

        assertThat(data.getTemperature()).isGreaterThanOrEqualTo(new java.math.BigDecimal("59.000"));
    }

    private SimulatedDataCollector collector(SimulationStateStore.DeviceState state, EnergyDevice device) {
        SimulationStateStore store = mock(SimulationStateStore.class);
        when(store.get(device)).thenReturn(state);
        MonitoringProperties properties = new MonitoringProperties();
        properties.setIntervalMs(5000);
        return new SimulatedDataCollector(store, properties);
    }

    private EnergyDevice battery(Long id) {
        EnergyDevice device = new EnergyDevice();
        device.setId(id);
        device.setDeviceType("BATTERY");
        device.setStatus("ONLINE");
        return device;
    }

    private SimulationStateStore.DeviceState baseState(double soc, double temperature, double cycleCount,
                                                        double ratedCapacity, double actualCapacity) {
        SimulationStateStore.DeviceState state = new SimulationStateStore.DeviceState();
        state.soc = soc;
        state.temperature = temperature;
        state.currentValue = 0;
        state.cycleCount = cycleCount;
        state.ratedCapacityAh = ratedCapacity;
        state.actualCapacityAh = actualCapacity;
        return state;
    }
}
