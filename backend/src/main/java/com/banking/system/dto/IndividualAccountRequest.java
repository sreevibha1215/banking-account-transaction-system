package com.banking.system.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record IndividualAccountRequest(

        @NotNull(message = "Customer ID is required")
        @Positive(message = "Customer ID must be positive")
        Long customerId,

        @NotBlank(message = "Account type is required")
        @Pattern(
                regexp = "SAVINGS|CURRENT|NRE|NRO",
                message = "Invalid account type"
        )
        String accountType

) {
}