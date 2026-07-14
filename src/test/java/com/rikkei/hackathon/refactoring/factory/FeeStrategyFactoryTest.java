package com.rikkei.hackathon.refactoring.factory;

import com.rikkei.hackathon.refactoring.exception.UnsupportedTransferTypeException;
import com.rikkei.hackathon.refactoring.model.TransferType;
import com.rikkei.hackathon.refactoring.strategy.FeeStrategy;
import com.rikkei.hackathon.refactoring.strategy.InternalFeeStrategy;
import com.rikkei.hackathon.refactoring.strategy.Napas247FeeStrategy;
import com.rikkei.hackathon.refactoring.strategy.SwiftFeeStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeeStrategyFactoryTest {

    @Test
    void givenAllStrategies_whenGetInternal_thenReturnInternalStrategy() {
        FeeStrategyFactory factory = createFactory();

        FeeStrategy strategy =
                factory.getStrategy(TransferType.INTERNAL);

        assertThat(strategy)
                .isInstanceOf(InternalFeeStrategy.class);
    }

    @Test
    void givenAllStrategies_whenGetNapas_thenReturnNapasStrategy() {
        FeeStrategyFactory factory = createFactory();

        FeeStrategy strategy =
                factory.getStrategy(TransferType.NAPAS_247);

        assertThat(strategy)
                .isInstanceOf(Napas247FeeStrategy.class);
    }

    @Test
    void givenAllStrategies_whenGetSwift_thenReturnSwiftStrategy() {
        FeeStrategyFactory factory = createFactory();

        FeeStrategy strategy =
                factory.getStrategy(TransferType.SWIFT);

        assertThat(strategy)
                .isInstanceOf(SwiftFeeStrategy.class);
    }

    @Test
    void givenNullTransferType_whenGetStrategy_thenThrowException() {
        FeeStrategyFactory factory = createFactory();

        assertThatThrownBy(() -> factory.getStrategy(null))
                .isInstanceOf(
                        UnsupportedTransferTypeException.class
                )
                .hasMessage("Transfer type must not be null");
    }

    @Test
    void givenMissingSwiftStrategy_whenGetSwift_thenThrowException() {
        FeeStrategyFactory factory = new FeeStrategyFactory(
                List.of(
                        new InternalFeeStrategy(),
                        new Napas247FeeStrategy()
                )
        );

        assertThatThrownBy(
                () -> factory.getStrategy(TransferType.SWIFT)
        )
                .isInstanceOf(
                        UnsupportedTransferTypeException.class
                )
                .hasMessageContaining("SWIFT");
    }

    @Test
    void givenDuplicateStrategies_whenCreateFactory_thenThrowException() {
        FeeStrategy duplicateInternalStrategy =
                new FeeStrategy() {
                    @Override
                    public TransferType getSupportedType() {
                        return TransferType.INTERNAL;
                    }

                    @Override
                    public BigDecimal calculateFee(
                            BigDecimal amount
                    ) {
                        return BigDecimal.ZERO;
                    }
                };

        List<FeeStrategy> strategies = List.of(
                new InternalFeeStrategy(),
                duplicateInternalStrategy
        );

        assertThatThrownBy(
                () -> new FeeStrategyFactory(strategies)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Duplicate fee strategy"
                );
    }

    @Test
    void givenEmptyStrategyList_whenCreateFactory_thenThrowException() {
        assertThatThrownBy(
                () -> new FeeStrategyFactory(List.of())
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "Fee strategy list must not be null or empty"
                );
    }

    private FeeStrategyFactory createFactory() {
        return new FeeStrategyFactory(
                List.of(
                        new InternalFeeStrategy(),
                        new Napas247FeeStrategy(),
                        new SwiftFeeStrategy()
                )
        );
    }
}