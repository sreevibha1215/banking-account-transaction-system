package com.banking.system.dto;

import com.banking.system.entity.Transaction;
import java.math.BigDecimal;

public record TransactionResponse(

    Long transactionId,
    Long operationId,
    Long accountId,
    String transactionType,
    BigDecimal amount,
    BigDecimal balanceAfter

) {

    public static TransactionResponse from(Transaction transaction) {

        return new TransactionResponse(
            transaction.getTransactionId(),
            transaction.getOperation().getOperationId(),
            transaction.getAccount().getAccountId(),
            transaction.getTransactionType(),
            transaction.getAmount(),
            transaction.getBalanceAfter()
        );
    }
}