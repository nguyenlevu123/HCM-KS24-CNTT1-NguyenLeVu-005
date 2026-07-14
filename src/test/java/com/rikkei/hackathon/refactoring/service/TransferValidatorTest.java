package com.rikkei.hackathon.refactoring.service;

import com.rikkei.hackathon.refactoring.exception.InsufficientBalanceException;
import com.rikkei.hackathon.refactoring.exception.InvalidAccountException;
import com.rikkei.hackathon.refactoring.exception.InvalidTransferAmountException;
import com.rikkei.hackathon.refactoring.exception.UnsupportedTransferTypeException;
import com.rikkei.hackathon.refactoring.model.Account;
import com.rikkei.hackathon.refactoring.model.TransferType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferValidatorTest {

    private TransferValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TransferValidator();
    }

    @Test
    void givenValidRequest_whenValidateRequest_thenDoNotThrowException() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        assertThatCode(() -> validator.validateRequest(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.INTERNAL
        )).doesNotThrowAnyException();
    }

    @Test
    void givenNullSourceAccount_whenValidateRequest_thenThrowException() {
        Account toAccount = account("ACC002", "1000000");

        assertThatThrownBy(() -> validator.validateRequest(
                null,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.INTERNAL
        ))
                .isInstanceOf(InvalidAccountException.class)
                .hasMessage("Source account must not be null");
    }

    @Test
    void givenNullDestinationAccount_whenValidateRequest_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");

        assertThatThrownBy(() -> validator.validateRequest(
                fromAccount,
                null,
                new BigDecimal("1000000"),
                TransferType.INTERNAL
        ))
                .isInstanceOf(InvalidAccountException.class)
                .hasMessage("Destination account must not be null");
    }

    @Test
    void givenSameAccountNumber_whenValidateRequest_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC001", "1000000");

        assertThatThrownBy(() -> validator.validateRequest(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                TransferType.INTERNAL
        ))
                .isInstanceOf(InvalidAccountException.class)
                .hasMessage(
                        "Source and destination accounts must be different"
                );
    }

    @Test
    void givenNullAmount_whenValidateRequest_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        assertThatThrownBy(() -> validator.validateRequest(
                fromAccount,
                toAccount,
                null,
                TransferType.INTERNAL
        ))
                .isInstanceOf(InvalidTransferAmountException.class)
                .hasMessage("Transfer amount must not be null");
    }

    @Test
    void givenZeroAmount_whenValidateRequest_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        assertThatThrownBy(() -> validator.validateRequest(
                fromAccount,
                toAccount,
                BigDecimal.ZERO,
                TransferType.INTERNAL
        ))
                .isInstanceOf(InvalidTransferAmountException.class)
                .hasMessage(
                        "Transfer amount must be greater than zero"
                );
    }

    @Test
    void givenNegativeAmount_whenValidateRequest_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        assertThatThrownBy(() -> validator.validateRequest(
                fromAccount,
                toAccount,
                new BigDecimal("-1000"),
                TransferType.INTERNAL
        ))
                .isInstanceOf(InvalidTransferAmountException.class)
                .hasMessage(
                        "Transfer amount must be greater than zero"
                );
    }

    @Test
    void givenNullTransferType_whenValidateRequest_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");
        Account toAccount = account("ACC002", "1000000");

        assertThatThrownBy(() -> validator.validateRequest(
                fromAccount,
                toAccount,
                new BigDecimal("1000000"),
                null
        ))
                .isInstanceOf(
                        UnsupportedTransferTypeException.class
                )
                .hasMessage("Transfer type must not be null");
    }

    @Test
    void givenSufficientBalance_whenValidateBalance_thenDoNotThrowException() {
        Account fromAccount = account("ACC001", "1002000");

        assertThatCode(() ->
                validator.validateSufficientBalance(
                        fromAccount,
                        new BigDecimal("1002000")
                )
        ).doesNotThrowAnyException();
    }

    @Test
    void givenBalanceEnoughForAmountButNotFee_whenValidateBalance_thenThrowException() {
        Account fromAccount = account("ACC001", "1001000");

        assertThatThrownBy(() ->
                validator.validateSufficientBalance(
                        fromAccount,
                        new BigDecimal("1002000")
                )
        )
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("Insufficient balance");
    }

    @Test
    void givenNullTotalDebit_whenValidateBalance_thenThrowException() {
        Account fromAccount = account("ACC001", "5000000");

        assertThatThrownBy(() ->
                validator.validateSufficientBalance(
                        fromAccount,
                        null
                )
        )
                .isInstanceOf(
                        InvalidTransferAmountException.class
                )
                .hasMessage("Total debit must not be null");
    }

    private Account account(String accountNumber, String balance) {
        return new Account(
                accountNumber,
                new BigDecimal(balance)
        );
    }
}