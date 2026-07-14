package com.rikkei.hackathon.refactoring.strategy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InternalFeeStrategyTest {

    private final InternalFeeStrategy strategy =
            new InternalFeeStrategy();

    @Test
    void givenValidAmount_whenCalculateFee_thenReturnZero() {
        BigDecimal amount = new BigDecimal("1000000");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void givenNullAmount_whenCalculateFee_thenThrowException() {
        assertThatThrownBy(() -> strategy.calculateFee(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Amount must not be null");
    }

    @Test
    void givenZeroAmount_whenCalculateFee_thenThrowException() {
        assertThatThrownBy(
                () -> strategy.calculateFee(BigDecimal.ZERO)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Amount must be greater than zero");
    }

    @Test
    void givenNegativeAmount_whenCalculateFee_thenThrowException() {
        BigDecimal amount = new BigDecimal("-1000");

        assertThatThrownBy(() -> strategy.calculateFee(amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Amount must be greater than zero");
    }
}