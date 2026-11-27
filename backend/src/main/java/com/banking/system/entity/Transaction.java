
package com.banking.system.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Long transactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operation_id", nullable = false)
    private BankingOperation operation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "transaction_type",
            nullable = false, length = 10)
    private String transactionType;

    @Column(name = "amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected Transaction() {
    }

public Transaction(
        BankingOperation operation,
        Account account,
        String transactionType,
        BigDecimal amount,
        BigDecimal balanceAfter
) {
    this.operation = operation;
    this.account = account;
    this.transactionType = transactionType;
    this.amount = amount;
    this.balanceAfter = balanceAfter;
}

public Long getTransactionId() {
    return transactionId;
}

public BankingOperation getOperation() {
    return operation;
}

public Account getAccount() {
    return account;
}

public String getTransactionType() {
    return transactionType;
}

public BigDecimal getAmount() {
    return amount;
}

public BigDecimal getBalanceAfter() {
    return balanceAfter;
}

public OffsetDateTime getCreatedAt() {
    return createdAt;
}

}
