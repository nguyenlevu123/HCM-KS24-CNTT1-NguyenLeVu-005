package com.rikkei.hackathon.refactoring.strategy;

import com.rikkei.hackathon.refactoring.model.TransferType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class InternalFeeStrategy implements FeeStrategy {

    @Override
    public TransferType getSupportedType() {
        return TransferType.INTERNAL;
    }

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        validateAmount(amount);
        return BigDecimal.ZERO;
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