package com.rikkei.hackathon.refactoring.service;

import com.rikkei.hackathon.refactoring.exception.InsufficientBalanceException;
import com.rikkei.hackathon.refactoring.exception.InvalidOtpException;
import com.rikkei.hackathon.refactoring.factory.FeeStrategyFactory;
import com.rikkei.hackathon.refactoring.model.Account;
import com.rikkei.hackathon.refactoring.model.Transaction;
import com.rikkei.hackathon.refactoring.model.TransactionStatus;
import com.rikkei.hackathon.refactoring.model.TransferType;
import com.rikkei.hackathon.refactoring.strategy.InternalFeeStrategy;
import com.rikkei.hackathon.refactoring.strategy.Napas247FeeStrategy;
import com.rikkei.hackathon.refactoring.strategy.SwiftFeeStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private OtpService otpService;

    @Mock
    private CoreBankingService coreBankingService;

    private TransferService transferService;

    @BeforeEach
    void setUp() {
        FeeStrategyFactory feeStrategyFactory =
                new FeeStrategyFactory(
                        List.of(
                                new InternalFeeStrategy(),
                                new Napas247FeeStrategy(),
                                new SwiftFeeStrategy()
                        )
                );

        TransferValidator transferValidator =
                new TransferValidator();

        transferService = new TransferService(
                feeStrategyFactory,
                transferValidator,
                otpService,
                coreBankingService
        );
    }

    @Test
    void givenInternalTransfer_whenProcessTransfer_thenTransferSuccessfully() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        Transaction transaction = transferService.processTransfer(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.INTERNAL,
                "123456"
        );

        assertThat(transaction.getFee())
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertThat(fromAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("4000000"));

        assertThat(toAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("2000000"));

        assertThat(transaction.getStatus())
                .isEqualTo(TransactionStatus.SUCCESS);

        verify(otpService).verifyOtp("123456");
        verify(coreBankingService).synchronize(transaction);
    }

    @Test
    void givenNapasTransfer_whenProcessTransfer_thenDeductAmountAndFee() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        Transaction transaction = transferService.processTransfer(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.NAPAS_247,
                "123456"
        );

        assertThat(transaction.getFee())
                .isEqualByComparingTo(new BigDecimal("2000"));

        assertThat(fromAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("3998000"));

        assertThat(toAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("2000000"));
    }

    @Test
    void givenNapasAmountEqualThreshold_whenProcessTransfer_thenCharge5000() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        Transaction transaction = transferService.processTransfer(
                fromAccount,
                toAccount,
                new BigDecimal("2000000"),
                TransferType.NAPAS_247,
                "123456"
        );

        assertThat(transaction.getFee())
                .isEqualByComparingTo(new BigDecimal("5000"));

        assertThat(fromAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("2995000"));

        assertThat(toAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("3000000"));
    }

    @Test
    void givenSwiftTransfer_whenProcessTransfer_thenChargePercentageAndFixedFee() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        Transaction transaction = transferService.processTransfer(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.SWIFT,
                "123456"
        );

        assertThat(transaction.getFee())
                .isEqualByComparingTo(new BigDecimal("100000"));

        assertThat(fromAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("3900000"));

        assertThat(toAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("2000000"));
    }

    @Test
    void givenSuccessfulTransfer_whenProcessTransfer_thenReturnCorrectTransaction() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        Transaction transaction = transferService.processTransfer(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.NAPAS_247,
                "123456"
        );

        assertThat(transaction.getTransactionId()).isNotBlank();

        assertThat(transaction.getSourceAccountNumber())
                .isEqualTo("ACC001");

        assertThat(transaction.getDestinationAccountNumber())
                .isEqualTo("ACC002");

        assertThat(transaction.getAmount())
                .isEqualByComparingTo(new BigDecimal("1000000"));

        assertThat(transaction.getFee())
                .isEqualByComparingTo(new BigDecimal("2000"));

        assertThat(transaction.getTransferType())
                .isEqualTo(TransferType.NAPAS_247);

        assertThat(transaction.getStatus())
                .isEqualTo(TransactionStatus.SUCCESS);

        assertThat(transaction.getCreatedAt()).isNotNull();
    }

    @Test
    void givenSuccessfulTransfer_whenSynchronize_thenSendCorrectTransaction() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        transferService.processTransfer(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.INTERNAL,
                "123456"
        );

        ArgumentCaptor<Transaction> transactionCaptor =
                ArgumentCaptor.forClass(Transaction.class);

        verify(coreBankingService)
                .synchronize(transactionCaptor.capture());

        Transaction capturedTransaction =
                transactionCaptor.getValue();

        assertThat(capturedTransaction.getSourceAccountNumber())
                .isEqualTo("ACC001");

        assertThat(capturedTransaction.getDestinationAccountNumber())
                .isEqualTo("ACC002");

        assertThat(capturedTransaction.getStatus())
                .isEqualTo(TransactionStatus.SUCCESS);
    }

    @Test
    void givenInvalidOtp_whenProcessTransfer_thenBalancesRemainUnchanged() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        doThrow(new InvalidOtpException("Invalid OTP"))
                .when(otpService)
                .verifyOtp("wrong-otp");

        assertThatThrownBy(() ->
                transferService.processTransfer(
                        fromAccount,
                        toAccount,
                        new BigDecimal("1000000"),
                        TransferType.INTERNAL,
                        "wrong-otp"
                )
        )
                .isInstanceOf(InvalidOtpException.class)
                .hasMessage("Invalid OTP");

        assertThat(fromAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("5000000"));

        assertThat(toAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("1000000"));

        verify(coreBankingService, never())
                .synchronize(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void givenInsufficientBalance_whenProcessTransfer_thenDoNotCallOtpOrCoreBanking() {
        Account fromAccount = account("ACC001", "1001000");
        Account toAccount = account("ACC002", "1000000");

        assertThatThrownBy(() ->
                transferService.processTransfer(
                        fromAccount,
                        toAccount,
                        new BigDecimal("1000000"),
                        TransferType.NAPAS_247,
                        "123456"
                )
        )
                .isInstanceOf(InsufficientBalanceException.class);

        assertThat(fromAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("1001000"));

        assertThat(toAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("1000000"));

        verify(otpService, never())
                .verifyOtp(org.mockito.ArgumentMatchers.anyString());

        verify(coreBankingService, never())
                .synchronize(org.mockito.ArgumentMatchers.any());
    }

    private Account account(String accountNumber, String balance) {
        return new Account(
                accountNumber,
                new BigDecimal(balance)
        );
    }
}