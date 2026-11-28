package com.banking.system.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record BankingTransactionRequest(

    @NotBlank(message = "Request ID is required")
    @Size(max = 100, message = "Request ID is too long")
    String requestId,

    @NotNull(message = "Account ID is required")
    @Positive(message = "Account ID must be positive")
    Long accountId,

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01",
                message = "Amount must be at least 0.01")
    @Digits(integer = 17, fraction = 2,
            message = "Invalid amount precision")
    BigDecimal amount

) {
}