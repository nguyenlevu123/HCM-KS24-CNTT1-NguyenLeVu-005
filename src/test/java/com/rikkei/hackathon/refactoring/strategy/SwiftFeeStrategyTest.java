package com.rikkei.hackathon.refactoring.strategy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SwiftFeeStrategyTest {

    private final SwiftFeeStrategy strategy =
            new SwiftFeeStrategy();

    @Test
    void givenOneMillion_whenCalculateFee_thenReturnOneHundredThousand() {
        BigDecimal amount = new BigDecimal("1000000");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee)
                .isEqualByComparingTo(new BigDecimal("100000"));
    }

    @Test
    void givenTwoMillion_whenCalculateFee_thenReturnOneHundredFiftyThousand() {
        BigDecimal amount = new BigDecimal("2000000");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee)
                .isEqualByComparingTo(new BigDecimal("150000"));
    }

    @Test
    void givenDecimalAmount_whenCalculateFee_thenCalculatePrecisely() {
        BigDecimal amount = new BigDecimal("1000000.50");

        BigDecimal fee = strategy.calculateFee(amount);

        assertThat(fee)
                .isEqualByComparingTo(new BigDecimal("100000.0250"));
    }

    @Test
    void givenNullAmount_whenCalculateFee_thenThrowException() {
        assertThatThrownBy(() -> strategy.calculateFee(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Amount must not be null");
    }

    @Test
    void givenNegativeAmount_whenCalculateFee_thenThrowException() {
        BigDecimal amount = new BigDecimal("-100000");

        assertThatThrownBy(() -> strategy.calculateFee(amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Amount must be greater than zero");
    }
}