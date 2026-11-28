package com.banking.system.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TransferRequest(

    @NotBlank(message = "Request ID is required")
    @Size(max = 100, message = "Request ID is too long")
    String requestId,

    @NotNull(message = "Sender account ID is required")
    @Positive(message = "Sender account ID must be positive")
    Long senderAccountId,

    @NotNull(message = "Receiver account ID is required")
    @Positive(message = "Receiver account ID must be positive")
    Long receiverAccountId,

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01",
                message = "Amount must be at least 0.01")
    @Digits(integer = 17, fraction = 2,
            message = "Invalid amount precision")
    BigDecimal amount

) {
}