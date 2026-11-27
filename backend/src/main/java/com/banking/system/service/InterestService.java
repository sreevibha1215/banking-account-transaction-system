package com.banking.system.service;

import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.InterestRecordRepository;
import com.banking.system.repository.BankingOperationRepository;
import com.banking.system.repository.TransactionRepository;
import com.banking.system.entity.Account;
import com.banking.system.exception.BusinessException;
import com.banking.system.entity.BankingOperation;
import com.banking.system.entity.InterestRecord;
import com.banking.system.entity.Transaction;

import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import java.time.LocalDate;
import java.time.YearMonth;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class InterestService {

    private static final BigDecimal ANNUAL_RATE =
            new BigDecimal("4.00");

    private static final BigDecimal INTEREST_DIVISOR =
            new BigDecimal("1200");

    private final AccountRepository accountRepository;
    private final InterestRecordRepository interestRecordRepository;
    private final BankingOperationRepository bankingOperationRepository;
    private final TransactionRepository transactionRepository;

    public InterestService(
            AccountRepository accountRepository,
            InterestRecordRepository interestRecordRepository,
            BankingOperationRepository bankingOperationRepository,
            TransactionRepository transactionRepository) {

        this.accountRepository = accountRepository;
        this.interestRecordRepository = interestRecordRepository;
        this.bankingOperationRepository = bankingOperationRepository;
        this.transactionRepository = transactionRepository;
    }

    private BigDecimal calculateMonthlyInterest(
            BigDecimal eligibleBalance) {

        return eligibleBalance
                .multiply(ANNUAL_RATE)
                .divide(
                        INTEREST_DIVISOR,
                        2,
                        RoundingMode.HALF_UP
                );
    }
    private void validateInterestRequest(
        Long accountId,
        LocalDate interestMonth) {

    if (accountId == null || accountId <= 0) {
        throw new BusinessException("Invalid account ID");
    }

    if (interestMonth == null
            || interestMonth.getDayOfMonth() != 1) {

        throw new BusinessException(
                "Interest month must be the first day of a month"
        );
    }

    if (YearMonth.from(interestMonth)
            .isAfter(YearMonth.now())) {

        throw new BusinessException(
                "Cannot process interest for a future month"
        );
    }
}
private void validateInterestEligibility(Account account) {

    if (!"SAVINGS".equals(account.getAccountType())) {
        throw new BusinessException(
                "Interest is applicable to savings accounts only"
        );
    }

    if (!"ACTIVE".equals(account.getStatus())) {
        throw new BusinessException(
                "Account is not active"
        );
    }
}
private String generateInterestRequestId(
        Long accountId,
        LocalDate interestMonth) {

    return "INTEREST-" + accountId
            + "-" + YearMonth.from(interestMonth);
}
@Transactional
public InterestRecord processMonthlyInterest(
        Long accountId,
        LocalDate interestMonth) {

    validateInterestRequest(accountId, interestMonth);

    Account account = accountRepository
            .findByIdForUpdate(accountId)
            .orElseThrow(() ->
                    new BusinessException("Account not found"));

    Optional<InterestRecord> existingRecord =
            interestRecordRepository
                    .findByAccount_AccountIdAndInterestMonth(
                            accountId,
                            interestMonth
                    );

    if (existingRecord.isPresent()) {
        return existingRecord.get();
    }

    validateInterestEligibility(account);

    BigDecimal eligibleBalance = account.getBalance();

    BigDecimal interestAmount =
            calculateMonthlyInterest(eligibleBalance);

    String requestId = generateInterestRequestId(
            accountId,
            interestMonth
    );

    if (bankingOperationRepository
            .findByRequestId(requestId).isPresent()) {

        throw new BusinessException(
                "Interest request ID already exists"
        );
    }

    if (interestAmount.signum() > 0) {

        BankingOperation operation =
                new BankingOperation(requestId, "INTEREST");

        BankingOperation savedOperation =
                bankingOperationRepository.saveAndFlush(operation);

        account.credit(interestAmount);

        Transaction transaction = new Transaction(
                savedOperation,
                account,
                "CREDIT",
                interestAmount,
                account.getBalance()
        );

        transactionRepository.save(transaction);

        savedOperation.markSuccess();
    }

    InterestRecord interestRecord = new InterestRecord(
            account,
            interestMonth,
            eligibleBalance,
            ANNUAL_RATE,
            interestAmount
    );

    return interestRecordRepository.save(interestRecord);
}
}