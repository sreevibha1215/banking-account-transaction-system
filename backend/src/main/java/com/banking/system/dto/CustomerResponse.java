package com.banking.system.dto;

import com.banking.system.entity.Customer;

public record CustomerResponse(

        Long customerId,
        String fullName,
        String email,
        String phoneNumber,
        String customerType,
        String kycStatus

) {

    public static CustomerResponse from(Customer customer) {

        return new CustomerResponse(
                customer.getCustomerId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getPhoneNumber(),
                customer.getCustomerType(),
                customer.getKycStatus()
        );
    }
}