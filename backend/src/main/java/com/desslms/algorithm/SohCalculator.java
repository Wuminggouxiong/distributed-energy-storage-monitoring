package com.desslms.algorithm;

import com.desslms.common.BusinessException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 基于实测可用容量的简化 SOH 计算：SOH = 实际可用容量 / 额定容量 * 100%。
 */
@Component
public class SohCalculator {

    public BigDecimal calculate(BigDecimal actualCapacityAh, BigDecimal ratedCapacityAh) {
        if (actualCapacityAh == null || actualCapacityAh.compareTo(BigDecimal.ZERO) < 0) {
            throw BusinessException.badRequest("实际可用容量不能为负数");
        }
        if (ratedCapacityAh == null || ratedCapacityAh.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("额定容量必须大于0");
        }
        return actualCapacityAh
                .multiply(BigDecimal.valueOf(100))
                .divide(ratedCapacityAh, 4, RoundingMode.HALF_UP);
    }
}
