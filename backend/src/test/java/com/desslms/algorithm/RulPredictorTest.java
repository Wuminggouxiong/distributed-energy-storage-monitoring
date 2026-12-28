package com.desslms.algorithm;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RulPredictorTest {

    private final RulPredictor predictor = new RulPredictor();

    @Test
    void predictsRemainingCyclesForClearLinearDecay() {
        RulPredictor.Prediction prediction = predictor.predict(linearPoints(0.01), new BigDecimal("300"), new BigDecimal("97"));

        assertThat(prediction.status()).isEqualTo("OK");
        assertThat(prediction.predictedEndCycle()).isEqualByComparingTo("2000.000");
        assertThat(prediction.rulCycles()).isEqualByComparingTo("1700.000");
        assertThat(prediction.rSquared()).isEqualByComparingTo("1.000000");
    }

    @Test
    void reportsInsufficientDataWhenFewerThanFivePoints() {
        List<RulPredictor.SohPoint> points = linearPoints(0.01).subList(0, 4);
        RulPredictor.Prediction prediction = predictor.predict(points, new BigDecimal("300"), new BigDecimal("97"));

        assertThat(prediction.status()).isEqualTo("INSUFFICIENT_DATA");
        assertThat(prediction.rulCycles()).isNull();
    }

    @Test
    void refusesFinitePredictionWhenTrendIsNotDecaying() {
        List<RulPredictor.SohPoint> points = List.of(
                point(100, 94), point(200, 94.5), point(300, 95), point(400, 95.5), point(500, 96)
        );
        RulPredictor.Prediction prediction = predictor.predict(points, new BigDecimal("500"), new BigDecimal("96"));

        assertThat(prediction.status()).isEqualTo("NOT_DECAYING");
        assertThat(prediction.rulCycles()).isNull();
    }

    @Test
    void refusesPredictionWhenTrendIsUnreliable() {
        List<RulPredictor.SohPoint> points = List.of(
                point(100, 100), point(200, 80), point(300, 99), point(400, 82), point(500, 98)
        );
        RulPredictor.Prediction prediction = predictor.predict(points, new BigDecimal("500"), new BigDecimal("98"));

        assertThat(prediction.status()).isEqualTo("UNRELIABLE_TREND");
        assertThat(prediction.rulCycles()).isNull();
    }

    @Test
    void refusesUnreasonablyLongPredictionRange() {
        RulPredictor.Prediction prediction = predictor.predict(linearPoints(0.0001), new BigDecimal("100"), new BigDecimal("99.99"));

        assertThat(prediction.status()).isEqualTo("EXCESSIVE_RANGE");
        assertThat(prediction.rulCycles()).isNull();
    }

    @Test
    void returnsZeroWhenEndOfLifeAlreadyReached() {
        RulPredictor.Prediction prediction = predictor.predict(linearPoints(0.01), new BigDecimal("2200"), new BigDecimal("79.5"));

        assertThat(prediction.status()).isEqualTo("REACHED_END_OF_LIFE");
        assertThat(prediction.rulCycles()).isEqualByComparingTo("0.000");
    }

    private List<RulPredictor.SohPoint> linearPoints(double decayPerCycle) {
        List<RulPredictor.SohPoint> points = new ArrayList<>();
        for (int cycle = 100; cycle <= 500; cycle += 100) {
            points.add(point(cycle, 100 - cycle * decayPerCycle));
        }
        return points;
    }

    private RulPredictor.SohPoint point(double cycle, double soh) {
        return new RulPredictor.SohPoint(BigDecimal.valueOf(cycle), BigDecimal.valueOf(soh));
    }
}
