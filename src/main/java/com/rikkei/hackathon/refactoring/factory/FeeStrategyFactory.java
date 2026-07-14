package com.rikkei.hackathon.refactoring.factory;

import com.rikkei.hackathon.refactoring.exception.UnsupportedTransferTypeException;
import com.rikkei.hackathon.refactoring.model.TransferType;
import com.rikkei.hackathon.refactoring.strategy.FeeStrategy;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class FeeStrategyFactory {

    private final Map<TransferType, FeeStrategy> strategies;

    public FeeStrategyFactory(List<FeeStrategy> feeStrategies) {
        if (feeStrategies == null || feeStrategies.isEmpty()) {
            throw new IllegalArgumentException(
                    "Fee strategy list must not be null or empty"
            );
        }

        Map<TransferType, FeeStrategy> strategyMap =
                new EnumMap<>(TransferType.class);

        for (FeeStrategy strategy : feeStrategies) {
            Objects.requireNonNull(
                    strategy,
                    "Fee strategy must not be null"
            );

            TransferType supportedType = Objects.requireNonNull(
                    strategy.getSupportedType(),
                    "Supported transfer type must not be null"
            );

            FeeStrategy existingStrategy =
                    strategyMap.putIfAbsent(supportedType, strategy);

            if (existingStrategy != null) {
                throw new IllegalStateException(
                        "Duplicate fee strategy for transfer type: "
                                + supportedType
                );
            }
        }

        this.strategies = Collections.unmodifiableMap(strategyMap);
    }

    public FeeStrategy getStrategy(TransferType transferType) {
        if (transferType == null) {
            throw new UnsupportedTransferTypeException(
                    "Transfer type must not be null"
            );
        }

        FeeStrategy strategy = strategies.get(transferType);

        if (strategy == null) {
            throw new UnsupportedTransferTypeException(
                    "Unsupported transfer type: " + transferType
            );
        }

        return strategy;
    }
}