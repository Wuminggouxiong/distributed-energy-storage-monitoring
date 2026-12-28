package com.desslms.simulation;

import com.desslms.entity.BatteryAssessment;
import com.desslms.entity.BatteryData;
import com.desslms.entity.EnergyDevice;
import com.desslms.mapper.AssessmentMapper;
import com.desslms.mapper.BatteryDataMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SimulationStateStore {

    private final Map<Long, DeviceState> states = new ConcurrentHashMap<>();
    private final BatteryDataMapper batteryDataMapper;
    private final AssessmentMapper assessmentMapper;

    public SimulationStateStore(BatteryDataMapper batteryDataMapper, AssessmentMapper assessmentMapper) {
        this.batteryDataMapper = batteryDataMapper;
        this.assessmentMapper = assessmentMapper;
    }

    public DeviceState get(EnergyDevice device) {
        return states.computeIfAbsent(device.getId(), id -> initialize(device));
    }

    private DeviceState initialize(EnergyDevice device) {
        DeviceState state = new DeviceState();
        double rated = device.getRatedCapacity() == null ? 280.0 : device.getRatedCapacity().doubleValue();
        state.ratedCapacityAh = rated;
        BatteryData latestData = batteryDataMapper.selectLatestByDeviceId(device.getId());
        if (latestData != null) {
            state.soc = latestData.getSoc().doubleValue();
            state.temperature = latestData.getTemperature().doubleValue();
            state.currentValue = latestData.getCurrentValue().doubleValue();
            state.cycleCount = latestData.getCycleCount().doubleValue();
            state.charging = state.currentValue < 0;
        } else {
            double seed = device.getId() == null ? 1 : device.getId();
            state.soc = 42 + (seed * 17) % 36;
            state.temperature = 26 + seed % 4;
            state.currentValue = 0;
            state.cycleCount = 120 + (seed * 73) % 480;
            state.charging = seed % 2 == 0;
        }
        BatteryAssessment latestAssessment = assessmentMapper.selectLatestByDeviceId(device.getId());
        if (latestAssessment != null && latestAssessment.getActualCapacityAh() != null) {
            state.actualCapacityAh = latestAssessment.getActualCapacityAh().doubleValue();
        } else {
            double health = Math.max(82.0, 100.0 - state.cycleCount * 0.008);
            state.actualCapacityAh = rated * health / 100.0;
        }
        state.tick = (int) (state.cycleCount * 10) % 360;
        return state;
    }

    public static class DeviceState {
        double ratedCapacityAh;
        double soc;
        double temperature;
        double currentValue;
        double cycleCount;
        double actualCapacityAh;
        boolean charging;
        int tick;
        String forcedFault;
        int faultTicksRemaining;
    }
}
