package com.banking.system.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.AssertTrue;

public record JointAccountRequest(

        @NotNull(message = "Primary customer ID is required")
        @Positive(message = "Primary customer ID must be positive")
        Long primaryCustomerId,

        @NotNull(message = "Secondary customer ID is required")
        @Positive(message = "Secondary customer ID must be positive")
        Long secondaryCustomerId,

        @NotBlank(message = "Account type is required")
        @Pattern(
                regexp = "SAVINGS|CURRENT",
                message = "Joint account type must be SAVINGS or CURRENT"
        )
        String accountType,

        @NotNull(message = "Primary consent is required")
        @AssertTrue(message = "Primary customer must provide consent")
        Boolean primaryConsent,

        @NotNull(message = "Secondary consent is required")
        @AssertTrue(message = "Secondary customer must provide consent")
        Boolean secondaryConsent

) {
}