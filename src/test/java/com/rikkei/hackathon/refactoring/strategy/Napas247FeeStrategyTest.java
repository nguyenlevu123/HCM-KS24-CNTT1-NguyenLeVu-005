package com.rikkei.hackathon.refactoring.strategy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Napas247FeeStrategyTest {

    private final Napas247FeeStrategy strategy =
            new Napas247FeeStrategy();

    @Test
    void givenAmountBelowThreshold_whenCalculateFee_thenReturn2000() {
        BigDecimal amount = new BigDecimal("1999999");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee)
                .isEqualByComparingTo(new BigDecimal("2000"));
    }

    @Test
    void givenAmountEqualThreshold_whenCalculateFee_thenReturn5000() {
        BigDecimal amount = new BigDecimal("2000000");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee)
                .isEqualByComparingTo(new BigDecimal("5000"));
    }

    @Test
    void givenAmountAboveThreshold_whenCalculateFee_thenReturn5000() {
        BigDecimal amount = new BigDecimal("3000000");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee)
                .isEqualByComparingTo(new BigDecimal("5000"));
    }

    @Test
    void givenNullAmount_whenCalculateFee_thenThrowException() {
        assertThatThrownBy(() -> strategy.calculateFee(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Amount must not be null");
    }

    @Test
    void givenNonPositiveAmount_whenCalculateFee_thenThrowException() {
        assertThatThrownBy(
                () -> strategy.calculateFee(BigDecimal.ZERO)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Amount must be greater than zero");
    }
}