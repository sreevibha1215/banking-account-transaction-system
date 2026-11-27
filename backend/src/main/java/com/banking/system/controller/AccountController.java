package com.banking.system.controller;

import com.banking.system.dto.IndividualAccountRequest;
import com.banking.system.dto.JointAccountRequest;
import com.banking.system.dto.AccountResponse;
import com.banking.system.entity.Account;
import com.banking.system.service.AccountService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/individual")
    public ResponseEntity<AccountResponse> createIndividualAccount(
            @Valid @RequestBody IndividualAccountRequest request) {

        Account account = accountService.createIndividualAccount(
                request.customerId(),
                request.accountType()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(AccountResponse.from(account));
    }

    @PostMapping("/joint")
    public ResponseEntity<AccountResponse> createJointAccount(
            @Valid @RequestBody JointAccountRequest request) {

        Account account = accountService.createJointAccount(
                request.primaryCustomerId(),
                request.secondaryCustomerId(),
                request.accountType(),
                request.primaryConsent(),
                request.secondaryConsent()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(AccountResponse.from(account));
    }
}