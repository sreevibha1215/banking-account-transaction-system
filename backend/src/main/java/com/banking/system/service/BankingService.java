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
private void validateTransferRequest(
        String requestId,
        Long senderAccountId,
        Long receiverAccountId,
        BigDecimal amount) {

    validateRequest(requestId, senderAccountId, amount);

    if (receiverAccountId == null || receiverAccountId <= 0) {
        throw new BusinessException("Invalid receiver account ID");
    }

    if (senderAccountId.equals(receiverAccountId)) {
        throw new BusinessException(
                "Cannot transfer to the same account"
        );
    }
}
private List<Transaction> handleExistingTransfer(
        BankingOperation operation,
        Long senderAccountId,
        Long receiverAccountId,
        BigDecimal amount) {

    if (!"TRANSFER".equals(operation.getOperationType())) {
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

    if (transactions.size() != 2) {
        throw new BusinessException(
                "Invalid existing transfer transactions"
        );
    }

    Transaction debitTransaction = transactions.stream()
            .filter(t -> "DEBIT".equals(t.getTransactionType()))
            .findFirst()
            .orElseThrow(() -> new BusinessException(
                    "Missing transfer debit transaction"
            ));

    Transaction creditTransaction = transactions.stream()
            .filter(t -> "CREDIT".equals(t.getTransactionType()))
            .findFirst()
            .orElseThrow(() -> new BusinessException(
                    "Missing transfer credit transaction"
            ));

    if (!senderAccountId.equals(
                debitTransaction.getAccount().getAccountId())
            || !receiverAccountId.equals(
                creditTransaction.getAccount().getAccountId())
            || amount.compareTo(debitTransaction.getAmount()) != 0
            || amount.compareTo(creditTransaction.getAmount()) != 0) {

        throw new BusinessException(
                "Request ID already used with different details"
        );
    }

    return List.of(debitTransaction, creditTransaction);
}
@Transactional
public List<Transaction> transfer(
        String requestId,
        Long senderAccountId,
        Long receiverAccountId,
        BigDecimal amount) {

    validateTransferRequest(
            requestId,
            senderAccountId,
            receiverAccountId,
            amount
    );

    Long firstAccountId = Math.min(
            senderAccountId, receiverAccountId
    );

    Long secondAccountId = Math.max(
            senderAccountId, receiverAccountId
    );

    Account firstAccount = accountRepository
            .findByIdForUpdate(firstAccountId)
            .orElseThrow(() ->
                    new BusinessException("Account not found")
            );

    Account secondAccount = accountRepository
            .findByIdForUpdate(secondAccountId)
            .orElseThrow(() ->
                    new BusinessException("Account not found")
            );

    Account sender = senderAccountId.equals(firstAccountId)
            ? firstAccount : secondAccount;

    Account receiver = receiverAccountId.equals(firstAccountId)
            ? firstAccount : secondAccount;

    Optional<BankingOperation> existingOperation =
            bankingOperationRepository.findByRequestId(requestId);

    if (existingOperation.isPresent()) {
        return handleExistingTransfer(
                existingOperation.get(),
                senderAccountId,
                receiverAccountId,
                amount
        );
    }

    BankingOperation operation =
            new BankingOperation(requestId, "TRANSFER");

    BankingOperation savedOperation =
            bankingOperationRepository.saveAndFlush(operation);

    sender.debit(amount);

    receiver.credit(amount);

    Transaction debitTransaction = new Transaction(
            savedOperation,
            sender,
            "DEBIT",
            amount,
            sender.getBalance()
    );

    Transaction creditTransaction = new Transaction(
            savedOperation,
            receiver,
            "CREDIT",
            amount,
            receiver.getBalance()
    );

    Transaction savedDebit =
            transactionRepository.save(debitTransaction);

    Transaction savedCredit =
            transactionRepository.save(creditTransaction);

    savedOperation.markSuccess();

    return List.of(savedDebit, savedCredit);
}
}
