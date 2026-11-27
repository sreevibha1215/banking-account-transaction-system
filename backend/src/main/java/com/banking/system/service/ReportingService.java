package com.banking.system.service;

import com.banking.system.entity.Account;
import com.banking.system.entity.Transaction;
import com.banking.system.entity.InterestRecord;
import com.banking.system.exception.BusinessException;
import com.banking.system.dto.TransactionSummary;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.TransactionRepository;
import com.banking.system.repository.InterestRecordRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportingService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final InterestRecordRepository interestRecordRepository;

    public ReportingService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            InterestRecordRepository interestRecordRepository) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.interestRecordRepository = interestRecordRepository;
    }
    private Account getExistingAccount(Long accountId) {

    if (accountId == null || accountId <= 0) {
        throw new BusinessException("Invalid account ID");
    }

    return accountRepository.findById(accountId)
            .orElseThrow(() ->
                    new BusinessException("Account not found"));
}
public BigDecimal getAccountBalance(Long accountId) {

    Account account = getExistingAccount(accountId);

    return account.getBalance();
}
public List<Transaction> getTransactionHistory(
        Long accountId) {

    getExistingAccount(accountId);

    return transactionRepository
            .findByAccount_AccountIdOrderByTransactionIdDesc(
                    accountId
            );
}
public List<InterestRecord> getInterestHistory(
        Long accountId) {

    getExistingAccount(accountId);

    return interestRecordRepository
            .findByAccount_AccountIdOrderByInterestMonthDesc(
                    accountId
            );
}
public TransactionSummary getTransactionSummary(
        Long accountId) {

    List<Transaction> transactions =
            getTransactionHistory(accountId);

    BigDecimal totalCredits = BigDecimal.ZERO;
    BigDecimal totalDebits = BigDecimal.ZERO;

    for (Transaction transaction : transactions) {

        if ("CREDIT".equals(
                transaction.getTransactionType())) {

            totalCredits = totalCredits.add(
                    transaction.getAmount()
            );

        } else if ("DEBIT".equals(
                transaction.getTransactionType())) {

            totalDebits = totalDebits.add(
                    transaction.getAmount()
            );
        }
    }

    BigDecimal netAmount =
            totalCredits.subtract(totalDebits);

    return new TransactionSummary(
            accountId,
            transactions.size(),
            totalCredits,
            totalDebits,
            netAmount
    );
}
}