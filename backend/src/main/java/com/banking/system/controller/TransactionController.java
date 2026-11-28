package com.banking.system.controller;

import com.banking.system.dto.BankingTransactionRequest;
import com.banking.system.dto.TransferRequest;
import com.banking.system.dto.TransactionResponse;
import com.banking.system.entity.Transaction;
import com.banking.system.service.BankingService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final BankingService bankingService;

    public TransactionController(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @Valid @RequestBody BankingTransactionRequest request) {

        Transaction transaction = bankingService.deposit(
                request.requestId(),
                request.accountId(),
                request.amount()
        );

        return ResponseEntity.ok(
                TransactionResponse.from(transaction)
        );
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @Valid @RequestBody BankingTransactionRequest request) {

        Transaction transaction = bankingService.withdraw(
                request.requestId(),
                request.accountId(),
                request.amount()
        );

        return ResponseEntity.ok(
                TransactionResponse.from(transaction)
        );
    }

    @PostMapping("/transfer")
    public ResponseEntity<List<TransactionResponse>> transfer(
            @Valid @RequestBody TransferRequest request) {

        List<Transaction> transactions = bankingService.transfer(
                request.requestId(),
                request.senderAccountId(),
                request.receiverAccountId(),
                request.amount()
        );

        List<TransactionResponse> responses = transactions.stream()
                .map(TransactionResponse::from)
                .toList();

        return ResponseEntity.ok(responses);
    }
}