package com.desslms.service;

import com.desslms.entity.BatteryData;
import com.desslms.vo.BatteryDataVO;

public final class ViewMapper {

    private ViewMapper() {
    }

    public static BatteryDataVO batteryData(BatteryData data) {
        if (data == null) {
            return null;
        }
        return new BatteryDataVO(data.getId(), data.getDeviceId(), data.getVoltage(), data.getCurrentValue(),
                data.getTemperature(), data.getSoc(), data.getSoh(), data.getPower(),
                data.getCycleCount(), data.getCollectTime());
    }
}
