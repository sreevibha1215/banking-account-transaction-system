package com.banking.system.controller;

import com.banking.system.dto.IndividualAccountRequest;
import com.banking.system.dto.JointAccountRequest;
import com.banking.system.dto.AccountResponse;
import com.banking.system.entity.Account;
import com.banking.system.service.AccountService;
import com.banking.system.dto.BalanceResponse;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.dto.InterestResponse;
import com.banking.system.dto.TransactionSummary;
import com.banking.system.service.ReportingService;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
private final ReportingService reportingService;

public AccountController(
        AccountService accountService,
        ReportingService reportingService) {

    this.accountService = accountService;
    this.reportingService = reportingService;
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
    @GetMapping("/{id}/balance")
public ResponseEntity<BalanceResponse> getBalance(
        @PathVariable("id") Long accountId) {

    return ResponseEntity.ok(
        new BalanceResponse(
            accountId,
            reportingService.getAccountBalance(accountId)
        )
    );
}

@GetMapping("/{id}/transactions")
public ResponseEntity<List<TransactionResponse>> getTransactions(
        @PathVariable("id") Long accountId) {

    return ResponseEntity.ok(
        reportingService.getTransactionHistory(accountId)
            .stream()
            .map(TransactionResponse::from)
            .toList()
    );
}

@GetMapping("/{id}/interest")
public ResponseEntity<List<InterestResponse>> getInterestHistory(
        @PathVariable("id") Long accountId) {

    return ResponseEntity.ok(
        reportingService.getInterestHistory(accountId)
            .stream()
            .map(InterestResponse::from)
            .toList()
    );
}

@GetMapping("/{id}/summary")
public ResponseEntity<TransactionSummary> getSummary(
        @PathVariable("id") Long accountId) {

    return ResponseEntity.ok(
        reportingService.getTransactionSummary(accountId)
    );
}
}