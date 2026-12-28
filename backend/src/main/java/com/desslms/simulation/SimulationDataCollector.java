package com.desslms.simulation;

import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;

import java.math.BigDecimal;

/**
 * 模拟采集与后续 MQTT / Modbus 真实采集之间的边界接口。
 */
public interface SimulationDataCollector {

    BatteryData collect(EnergyDevice device);

    BigDecimal measureActualCapacity(EnergyDevice device, BigDecimal currentCycleCount);

    void injectFault(Long deviceId, String faultType, int ticks);
}
