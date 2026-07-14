package com.rikkei.hackathon.refactoring.strategy;

import com.rikkei.hackathon.refactoring.model.TransferType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class SwiftFeeStrategy implements FeeStrategy {

    private static final BigDecimal PERCENTAGE_RATE =
            new BigDecimal("0.05");

    private static final BigDecimal FIXED_FEE =
            new BigDecimal("50000");

    @Override
    public TransferType getSupportedType() {
        return TransferType.SWIFT;
    }

    @Override
    public BigDecimal calculateFee(BigDecimal amount) {
        validateAmount(amount);

        BigDecimal percentageFee = amount.multiply(PERCENTAGE_RATE);

        return percentageFee.add(FIXED_FEE);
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