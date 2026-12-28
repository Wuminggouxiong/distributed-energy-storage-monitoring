package com.desslms.algorithm;

import com.desslms.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SohCalculatorTest {

    private final SohCalculator calculator = new SohCalculator();

    @Test
    void calculatesSohFromActualAndRatedCapacity() {
        BigDecimal soh = calculator.calculate(new BigDecimal("94"), new BigDecimal("100"));
        assertThat(soh).isEqualByComparingTo("94.0000");
    }

    @Test
    void supportsDecimalCapacityAndRoundsToFourPlaces() {
        BigDecimal soh = calculator.calculate(new BigDecimal("263.2000"), new BigDecimal("280.0000"));
        assertThat(soh).isEqualByComparingTo("94.0000");
    }

    @Test
    void rejectsInvalidCapacity() {
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("-1"), new BigDecimal("100")))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("90"), BigDecimal.ZERO))
                .isInstanceOf(BusinessException.class);
    }
}
