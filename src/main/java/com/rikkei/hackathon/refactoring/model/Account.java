package com.rikkei.hackathon.refactoring.model;

import java.math.BigDecimal;
import java.util.Objects;

public class Account {

    private final String accountNumber;
    private BigDecimal balance;

    public Account(String accountNumber, BigDecimal balance) {
        this.accountNumber = Objects.requireNonNull(
                accountNumber,
                "Account number must not be null"
        );

        this.balance = Objects.requireNonNull(
                balance,
                "Balance must not be null"
        );

        if (accountNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Account number must not be blank"
            );
        }

        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Initial balance must not be negative"
            );
        }
    }

    public void debit(BigDecimal amount) {
        Objects.requireNonNull(amount, "Debit amount must not be null");

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Debit amount must be greater than zero"
            );
        }

        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient balance"
            );
        }

        balance = balance.subtract(amount);
    }

    public void credit(BigDecimal amount) {
        Objects.requireNonNull(amount, "Credit amount must not be null");

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Credit amount must be greater than zero"
            );
        }

        balance = balance.add(amount);
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }
}