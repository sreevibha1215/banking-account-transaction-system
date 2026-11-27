package com.banking.system.dto;

import java.math.BigDecimal;

public record TransactionSummary(
        Long accountId,
        long transactionCount,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        BigDecimal netAmount
) {
}