package com.banking.system.controller;

import com.banking.system.dto.CustomerRegistrationRequest;
import com.banking.system.dto.CustomerResponse;
import com.banking.system.dto.KycUpdateRequest;
import com.banking.system.entity.Customer;
import com.banking.system.service.CustomerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> registerCustomer(
            @Valid @RequestBody CustomerRegistrationRequest request) {

        Customer customer = customerService.registerCustomer(
                request.fullName(),
                request.email(),
                request.phoneNumber(),
                request.customerType()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CustomerResponse.from(customer));
    }

    @PatchMapping("/{id}/kyc")
    public ResponseEntity<CustomerResponse> updateKycStatus(
            @PathVariable("id") Long customerId,
            @Valid @RequestBody KycUpdateRequest request) {

        Customer customer = customerService.updateKycStatus(
                customerId,
                request.kycStatus()
        );

        return ResponseEntity.ok(
                CustomerResponse.from(customer)
        );
    }
}