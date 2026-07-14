package com.rikkei.hackathon.refactoring.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Transaction {

    private final String transactionId;
    private final String sourceAccountNumber;
    private final String destinationAccountNumber;
    private final BigDecimal amount;
    private final BigDecimal fee;
    private final TransferType transferType;
    private final TransactionStatus status;
    private final LocalDateTime createdAt;

    public Transaction(
            String sourceAccountNumber,
            String destinationAccountNumber,
            BigDecimal amount,
            BigDecimal fee,
            TransferType transferType,
            TransactionStatus status
    ) {
        this.transactionId = UUID.randomUUID().toString();

        this.sourceAccountNumber = Objects.requireNonNull(
                sourceAccountNumber,
                "Source account number must not be null"
        );

        this.destinationAccountNumber = Objects.requireNonNull(
                destinationAccountNumber,
                "Destination account number must not be null"
        );

        this.amount = Objects.requireNonNull(
                amount,
                "Amount must not be null"
        );

        this.fee = Objects.requireNonNull(
                fee,
                "Fee must not be null"
        );

        this.transferType = Objects.requireNonNull(
                transferType,
                "Transfer type must not be null"
        );

        this.status = Objects.requireNonNull(
                status,
                "Transaction status must not be null"
        );

        this.createdAt = LocalDateTime.now();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getSourceAccountNumber() {
        return sourceAccountNumber;
    }

    public String getDestinationAccountNumber() {
        return destinationAccountNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public TransferType getTransferType() {
        return transferType;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}