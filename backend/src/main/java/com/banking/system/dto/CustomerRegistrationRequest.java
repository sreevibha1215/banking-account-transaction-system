package com.banking.system.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRegistrationRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name is too long")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email address")
        @Size(max = 255, message = "Email is too long")
        String email,

        @NotBlank(message = "Phone number is required")
        @Size(max = 20, message = "Phone number is too long")
        String phoneNumber,

        @NotBlank(message = "Customer type is required")
        @Pattern(
                regexp = "RESIDENT|NRI",
                message = "Customer type must be RESIDENT or NRI"
        )
        String customerType

) {
}