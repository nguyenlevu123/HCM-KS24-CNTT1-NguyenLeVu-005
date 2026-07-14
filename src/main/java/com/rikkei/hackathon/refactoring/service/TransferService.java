package com.rikkei.hackathon.refactoring.service;

import com.rikkei.hackathon.refactoring.factory.FeeStrategyFactory;
import com.rikkei.hackathon.refactoring.model.Account;
import com.rikkei.hackathon.refactoring.model.Transaction;
import com.rikkei.hackathon.refactoring.model.TransactionStatus;
import com.rikkei.hackathon.refactoring.model.TransferType;
import com.rikkei.hackathon.refactoring.strategy.FeeStrategy;

import java.math.BigDecimal;
import java.util.Objects;

public class TransferService {

    private final FeeStrategyFactory feeStrategyFactory;
    private final TransferValidator transferValidator;
    private final OtpService otpService;
    private final CoreBankingService coreBankingService;

    public TransferService(
            FeeStrategyFactory feeStrategyFactory,
            TransferValidator transferValidator,
            OtpService otpService,
            CoreBankingService coreBankingService
    ) {
        this.feeStrategyFactory = Objects.requireNonNull(
                feeStrategyFactory,
                "FeeStrategyFactory must not be null"
        );

        this.transferValidator = Objects.requireNonNull(
                transferValidator,
                "TransferValidator must not be null"
        );

        this.otpService = Objects.requireNonNull(
                otpService,
                "OtpService must not be null"
        );

        this.coreBankingService = Objects.requireNonNull(
                coreBankingService,
                "CoreBankingService must not be null"
        );
    }

    public Transaction processTransfer(
            Account fromAccount,
            Account toAccount,
            BigDecimal amount,
            TransferType transferType,
            String otp
    ) {
        transferValidator.validateRequest(
                fromAccount,
                toAccount,
                amount,
                transferType
        );

        FeeStrategy feeStrategy =
                feeStrategyFactory.getStrategy(transferType);

        BigDecimal fee = feeStrategy.calculateFee(amount);
        BigDecimal totalDebit = amount.add(fee);

        transferValidator.validateSufficientBalance(
                fromAccount,
                totalDebit
        );

        // OTP phải hợp lệ trước khi thay đổi số dư.
        otpService.verifyOtp(otp);

        fromAccount.debit(totalDebit);
        toAccount.credit(amount);

        Transaction transaction = new Transaction(
                fromAccount.getAccountNumber(),
                toAccount.getAccountNumber(),
                amount,
                fee,
                transferType,
                TransactionStatus.SUCCESS
        );

        coreBankingService.synchronize(transaction);

        return transaction;
    }
}