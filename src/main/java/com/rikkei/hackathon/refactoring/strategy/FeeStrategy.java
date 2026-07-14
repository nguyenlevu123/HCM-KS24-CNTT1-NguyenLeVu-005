package com.rikkei.hackathon.refactoring.strategy;

import com.rikkei.hackathon.refactoring.model.TransferType;

import java.math.BigDecimal;

public interface FeeStrategy {

    TransferType getSupportedType();

    BigDecimal calculateFee(BigDecimal amount);
}