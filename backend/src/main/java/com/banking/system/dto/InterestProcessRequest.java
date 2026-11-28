package com.banking.system.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record InterestProcessRequest(

    @NotNull(message = "Account ID is required")
    @Positive(message = "Account ID must be positive")
    Long accountId,

    @NotNull(message = "Interest month is required")
    LocalDate interestMonth

) {
}