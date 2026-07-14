package com.rikkei.hackathon.refactoring.service;

import com.rikkei.hackathon.refactoring.exception.InsufficientBalanceException;
import com.rikkei.hackathon.refactoring.exception.InvalidAccountException;
import com.rikkei.hackathon.refactoring.exception.InvalidTransferAmountException;
import com.rikkei.hackathon.refactoring.exception.UnsupportedTransferTypeException;
import com.rikkei.hackathon.refactoring.model.Account;
import com.rikkei.hackathon.refactoring.model.TransferType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class TransferValidator {

    public void validateRequest(
            Account fromAccount,
            Account toAccount,
            BigDecimal amount,
            TransferType transferType
    ) {
        validateAccounts(fromAccount, toAccount);
        validateAmount(amount);
        validateTransferType(transferType);
    }

    public void validateSufficientBalance(
            Account fromAccount,
            BigDecimal totalDebit
    ) {
        if (totalDebit == null) {
            throw new InvalidTransferAmountException(
                    "Total debit must not be null"
            );
        }

        if (fromAccount.getBalance().compareTo(totalDebit) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient balance. Required: "
                            + totalDebit
                            + ", available: "
                            + fromAccount.getBalance()
            );
        }
    }

    private void validateAccounts(
            Account fromAccount,
            Account toAccount
    ) {
        if (fromAccount == null) {
            throw new InvalidAccountException(
                    "Source account must not be null"
            );
        }

        if (toAccount == null) {
            throw new InvalidAccountException(
                    "Destination account must not be null"
            );
        }

        if (fromAccount.getAccountNumber().equals(
                toAccount.getAccountNumber()
        )) {
            throw new InvalidAccountException(
                    "Source and destination accounts must be different"
            );
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidTransferAmountException(
                    "Transfer amount must not be null"
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransferAmountException(
                    "Transfer amount must be greater than zero"
            );
        }
    }

    private void validateTransferType(TransferType transferType) {
        if (transferType == null) {
            throw new UnsupportedTransferTypeException(
                    "Transfer type must not be null"
            );
        }
    }
}