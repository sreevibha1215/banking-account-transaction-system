package com.banking.system.dto;

import java.math.BigDecimal;

public record BalanceResponse(
    Long accountId,
    BigDecimal balance
) {
}