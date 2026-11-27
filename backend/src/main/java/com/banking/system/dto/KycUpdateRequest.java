package com.banking.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record KycUpdateRequest(

        @NotBlank(message = "KYC status is required")
        @Pattern(
                regexp = "VERIFIED|REJECTED",
                message = "KYC status must be VERIFIED or REJECTED"
        )
        String kycStatus

) {
}