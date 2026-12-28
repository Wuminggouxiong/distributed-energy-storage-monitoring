package com.desslms.algorithm;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 演示用线性衰减模型：SOH = a + b * n，以 SOH=80% 作为寿命评估终点。
 * 仅用于课程设计与模拟数据，不代表工业级电池寿命预测结论。
 */
@Component
public class RulPredictor {

    public static final double END_OF_LIFE_SOH = 80.0;
    public static final int MIN_POINTS = 5;
    public static final double MIN_R_SQUARED = 0.60;
    public static final double MAX_REMAINING_CYCLES = 50_000.0;

    public record SohPoint(BigDecimal cycleCount, BigDecimal soh) {
    }

    public record Prediction(
            BigDecimal intercept,
            BigDecimal slope,
            BigDecimal rSquared,
            BigDecimal predictedEndCycle,
            BigDecimal rulCycles,
            String status,
            String note
    ) {
    }

    public Prediction predict(List<SohPoint> points, BigDecimal currentCycle, BigDecimal currentSoh) {
        if (currentSoh != null && currentSoh.doubleValue() <= END_OF_LIFE_SOH) {
            return new Prediction(null, null, null, scale(currentCycle.doubleValue(), 3),
                    scale(0, 3), "REACHED_END_OF_LIFE", "当前 SOH 已达到或低于 80% 演示寿命终点，剩余循环按 0 计。");
        }
        if (points == null || points.size() < MIN_POINTS) {
            return new Prediction(null, null, null, null, null, "INSUFFICIENT_DATA",
                    "历史评估记录不足 " + MIN_POINTS + " 条，暂无法给出可靠的剩余寿命估算。");
        }

        int n = points.size();
        double sumX = 0;
        double sumY = 0;
        for (SohPoint point : points) {
            sumX += point.cycleCount().doubleValue();
            sumY += point.soh().doubleValue();
        }
        double meanX = sumX / n;
        double meanY = sumY / n;
        double sxx = 0;
        double syy = 0;
        double sxy = 0;
        for (SohPoint point : points) {
            double dx = point.cycleCount().doubleValue() - meanX;
            double dy = point.soh().doubleValue() - meanY;
            sxx += dx * dx;
            syy += dy * dy;
            sxy += dx * dy;
        }
        if (sxx <= 1e-12) {
            return new Prediction(null, null, null, null, null, "INSUFFICIENT_DATA",
                    "历史评估对应的循环次数没有变化，无法拟合衰减趋势。");
        }

        double slope = sxy / sxx;
        double intercept = meanY - slope * meanX;
        double rSquared = syy <= 1e-12 ? 0 : (sxy * sxy) / (sxx * syy);

        BigDecimal interceptValue = scale(intercept, 6);
        BigDecimal slopeValue = scale(slope, 8);
        BigDecimal rSquaredValue = scale(rSquared, 6);

        if (slope >= 0) {
            return new Prediction(interceptValue, slopeValue, rSquaredValue, null, null, "NOT_DECAYING",
                    "拟合得到的衰减系数不小于 0，说明历史数据未体现衰减趋势，拒绝输出有限的剩余寿命。");
        }
        if (rSquared < MIN_R_SQUARED) {
            return new Prediction(interceptValue, slopeValue, rSquaredValue, null, null, "UNRELIABLE_TREND",
                    "历史健康度与循环次数的线性相关性较弱，预测结果不可靠，未输出剩余寿命。");
        }

        double predictedEndCycle = (END_OF_LIFE_SOH - intercept) / slope;
        if (predictedEndCycle <= currentCycle.doubleValue()) {
            return new Prediction(interceptValue, slopeValue, rSquaredValue, scale(predictedEndCycle, 3),
                    scale(0, 3), "REACHED_END_OF_LIFE", "线性模型预计寿命终点已到达，剩余循环按 0 计。");
        }

        double remainingCycles = predictedEndCycle - currentCycle.doubleValue();
        if (remainingCycles > MAX_REMAINING_CYCLES) {
            return new Prediction(interceptValue, slopeValue, rSquaredValue, null, null, "EXCESSIVE_RANGE",
                    "拟合衰减过缓，推算寿命超出演示模型可信范围，拒绝输出有限的剩余寿命。");
        }

        return new Prediction(interceptValue, slopeValue, rSquaredValue,
                scale(predictedEndCycle, 3), scale(remainingCycles, 3), "OK",
                "基于历史 SOH 与累计循环次数的线性回归估算，结果仅供演示参考。");
    }

    private BigDecimal scale(double value, int digits) {
        return BigDecimal.valueOf(value).setScale(digits, RoundingMode.HALF_UP);
    }
}
