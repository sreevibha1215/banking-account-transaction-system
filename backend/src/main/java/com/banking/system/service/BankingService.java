package com.banking.system.service;
import com.banking.system.entity.Account;
import com.banking.system.entity.BankingOperation;
import com.banking.system.entity.Transaction;
import com.banking.system.exception.BusinessException;

import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;



import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankingOperationRepository;
import com.banking.system.repository.TransactionRepository;

import org.springframework.stereotype.Service;

@Service
public class BankingService {

    private final AccountRepository accountRepository;

    private final BankingOperationRepository bankingOperationRepository;

    private final TransactionRepository transactionRepository;

    public BankingService(
            AccountRepository accountRepository,
            BankingOperationRepository bankingOperationRepository,
            TransactionRepository transactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.bankingOperationRepository = bankingOperationRepository;
        this.transactionRepository = transactionRepository;
    }

    private void validateRequest(
            String requestId,
            Long accountId,
            BigDecimal amount
    ) {

        if (requestId == null
                || requestId.isBlank()
                || requestId.length() > 100) {
            throw new BusinessException("Invalid request ID");
        }

        if (accountId == null || accountId <= 0) {
            throw new BusinessException("Invalid account ID");
        }

        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2) {
            throw new BusinessException("Invalid amount");
        }

        if (amount.compareTo(
                new BigDecimal("99999999999999999.99")) > 0) {
            throw new BusinessException("Amount limit exceeded");
        }
    }

    private Transaction handleExistingDeposit(
            BankingOperation operation,
            Long accountId,
            BigDecimal amount
    ) {

        if (!"DEPOSIT".equals(operation.getOperationType())) {
            throw new BusinessException(
                    "Request ID already used for another operation"
            );
        }

        if (!"SUCCESS".equals(operation.getStatus())) {
            throw new BusinessException(
                    "Existing operation is not successful"
            );
        }

        List<Transaction> transactions =
                transactionRepository.findByOperation_OperationId(
                        operation.getOperationId()
                );

        if (transactions.size() != 1) {
            throw new BusinessException(
                    "Invalid existing deposit transaction"
            );
        }

        Transaction transaction = transactions.get(0);

        if (!accountId.equals(
                    transaction.getAccount().getAccountId())
                || amount.compareTo(transaction.getAmount()) != 0
                || !"CREDIT".equals(
                    transaction.getTransactionType())) {

            throw new BusinessException(
                    "Request ID already used with different details"
            );
        }

        return transaction;
    }

    @Transactional
    public Transaction deposit(
            String requestId,
            Long accountId,
            BigDecimal amount
    ) {

        validateRequest(requestId, accountId, amount);

        Account account = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(() ->
                        new BusinessException("Account not found"));

        Optional<BankingOperation> existingOperation =
                bankingOperationRepository
                        .findByRequestId(requestId);

        if (existingOperation.isPresent()) {
            return handleExistingDeposit(
                    existingOperation.get(),
                    accountId,
                    amount
            );
        }

        BankingOperation operation = new BankingOperation(
                requestId,
                "DEPOSIT"
        );

        BankingOperation savedOperation =
                bankingOperationRepository.saveAndFlush(operation);

        account.credit(amount);

        Transaction transaction = new Transaction(
                savedOperation,
                account,
                "CREDIT",
                amount,
                account.getBalance()
        );

        Transaction savedTransaction =
                transactionRepository.save(transaction);

        savedOperation.markSuccess();

        return savedTransaction;
    }
private Transaction handleExistingWithdrawal(
        BankingOperation operation,
        Long accountId,
        BigDecimal amount) {

    if (!"WITHDRAWAL".equals(operation.getOperationType())) {
        throw new BusinessException(
                "Request ID already used for another operation"
        );
    }

    if (!"SUCCESS".equals(operation.getStatus())) {
        throw new BusinessException(
                "Existing operation is not successful"
        );
    }

    List<Transaction> transactions =
            transactionRepository.findByOperation_OperationId(
                    operation.getOperationId()
            );

    if (transactions.size() != 1) {
        throw new BusinessException(
                "Invalid existing withdrawal transaction"
        );
    }

    Transaction transaction = transactions.get(0);

    if (!accountId.equals(transaction.getAccount().getAccountId())
            || amount.compareTo(transaction.getAmount()) != 0
            || !"DEBIT".equals(transaction.getTransactionType())) {

        throw new BusinessException(
                "Request ID already used with different details"
        );
    }

    return transaction;
}
@Transactional
public Transaction withdraw(
        String requestId,
        Long accountId,
        BigDecimal amount) {

    validateRequest(requestId, accountId, amount);

    Account account = accountRepository
            .findByIdForUpdate(accountId)
            .orElseThrow(
                    () -> new BusinessException("Account not found")
            );

    Optional<BankingOperation> existingOperation =
            bankingOperationRepository.findByRequestId(requestId);

    if (existingOperation.isPresent()) {
        return handleExistingWithdrawal(
                existingOperation.get(),
                accountId,
                amount
        );
    }

    BankingOperation operation =
            new BankingOperation(requestId, "WITHDRAWAL");

    BankingOperation savedOperation =
            bankingOperationRepository.saveAndFlush(operation);

    account.debit(amount);

    Transaction transaction = new Transaction(
            savedOperation,
            account,
            "DEBIT",
            amount,
            account.getBalance()
    );

    Transaction savedTransaction =
            transactionRepository.save(transaction);

    savedOperation.markSuccess();

    return savedTransaction;
}
}
