package com.rikkei.hackathon.refactoring.strategy;

import com.rikkei.hackathon.refactoring.model.TransferType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class Napas247FeeStrategy implements FeeStrategy {

    private static final BigDecimal FEE_THRESHOLD =
            new BigDecimal("2000000");

    private static final BigDecimal LOWER_FEE =
            new BigDecimal("2000");

    private static final BigDecimal HIGHER_FEE =
            new BigDecimal("5000");

    @Override
    public TransferType getSupportedType() {
        return TransferType.NAPAS_247;
    }

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        validateAmount(amount);

        if (amount.compareTo(FEE_THRESHOLD) < 0) {
            return LOWER_FEE;
        }

        return HIGHER_FEE;
    }

    private void validateAmount(BigDecimal amount) {
        Objects.requireNonNull(amount, "Amount must not be null");

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero"
            );
        }
    }
}