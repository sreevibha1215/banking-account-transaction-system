package com.banking.system.service;

import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.entity.InterestRecord;
import com.banking.system.entity.BankingOperation;
import com.banking.system.entity.Transaction;
import com.banking.system.exception.BusinessException;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.InterestRecordRepository;
import com.banking.system.repository.BankingOperationRepository;
import com.banking.system.repository.TransactionRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class InterestServiceTest {

    @Autowired
    private InterestService interestService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private BankingService bankingService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private InterestRecordRepository interestRecordRepository;

    @Autowired
    private BankingOperationRepository bankingOperationRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private EntityManager entityManager;

    private Account createTestAccount(
            String email, String accountType) {

        Customer customer = customerService.registerCustomer(
                "Interest Test Customer",
                email,
                "9876543210",
                "RESIDENT"
        );

        customerService.updateKycStatus(
                customer.getCustomerId(),
                "VERIFIED"
        );

        return accountService.createIndividualAccount(
                customer.getCustomerId(),
                accountType
        );
    }
    @Test
void shouldCalculateAndCreditMonthlyInterest() {

    Account account = createTestAccount(
            "interest.success@example.com",
            "SAVINGS"
    );

    Long accountId = account.getAccountId();

    LocalDate month = YearMonth.now().atDay(1);

    bankingService.deposit(
            "TEST-INT-FUND-001",
            accountId,
            new BigDecimal("50000.00")
    );

    InterestRecord result =
            interestService.processMonthlyInterest(
                    accountId, month
            );

    assertNotNull(result.getInterestRecordId());

    entityManager.flush();
    entityManager.clear();

    Account foundAccount = accountRepository
            .findById(accountId).orElseThrow();

    assertEquals(0, new BigDecimal("50166.67")
            .compareTo(foundAccount.getBalance()));

    InterestRecord record = interestRecordRepository
            .findByAccount_AccountIdAndInterestMonth(
                    accountId, month
            ).orElseThrow();

    assertEquals(month, record.getInterestMonth());

    assertEquals(0, new BigDecimal("50000.00")
            .compareTo(record.getEligibleBalance()));

    assertEquals(0, new BigDecimal("4.00")
            .compareTo(record.getAnnualRate()));

    assertEquals(0, new BigDecimal("166.67")
            .compareTo(record.getInterestAmount()));

    String requestId = "INTEREST-" + accountId
            + "-" + YearMonth.from(month);

    BankingOperation operation = bankingOperationRepository
            .findByRequestId(requestId).orElseThrow();

    assertEquals("INTEREST", operation.getOperationType());
    assertEquals("SUCCESS", operation.getStatus());
    assertNotNull(operation.getCompletedAt());

    List<Transaction> transactions =
            transactionRepository.findByOperation_OperationId(
                    operation.getOperationId()
            );

    assertEquals(1, transactions.size());

    Transaction transaction = transactions.get(0);

    assertEquals("CREDIT", transaction.getTransactionType());

    assertEquals(accountId,
            transaction.getAccount().getAccountId());

    assertEquals(0, new BigDecimal("166.67")
            .compareTo(transaction.getAmount()));

    assertEquals(0, new BigDecimal("50166.67")
            .compareTo(transaction.getBalanceAfter()));
}
@Test
void shouldPreventDuplicateMonthlyInterest() {

    Account account = createTestAccount(
            "interest.duplicate@example.com",
            "SAVINGS"
    );

    Long accountId = account.getAccountId();

    LocalDate month = YearMonth.now().atDay(1);

    bankingService.deposit(
            "TEST-INT-FUND-002-A",
            accountId,
            new BigDecimal("30000.00")
    );

    InterestRecord first =
            interestService.processMonthlyInterest(
                    accountId, month
            );

    entityManager.flush();
    entityManager.clear();

    bankingService.deposit(
            "TEST-INT-FUND-002-B",
            accountId,
            new BigDecimal("20000.00")
    );

    InterestRecord second =
            interestService.processMonthlyInterest(
                    accountId, month
            );

    assertEquals(
            first.getInterestRecordId(),
            second.getInterestRecordId()
    );

    assertEquals(0, new BigDecimal("100.00")
            .compareTo(second.getInterestAmount()));

    entityManager.flush();
    entityManager.clear();

    Account foundAccount = accountRepository
            .findById(accountId).orElseThrow();

    assertEquals(0, new BigDecimal("50100.00")
            .compareTo(foundAccount.getBalance()));

    assertEquals(1, interestRecordRepository
            .findByAccount_AccountIdOrderByInterestMonthDesc(
                    accountId
            ).size());

    String requestId = "INTEREST-" + accountId
            + "-" + YearMonth.from(month);

    BankingOperation operation = bankingOperationRepository
            .findByRequestId(requestId).orElseThrow();

    assertEquals(1, transactionRepository
            .findByOperation_OperationId(
                    operation.getOperationId()
            ).size());
}
@Test
void shouldRecordZeroInterestWithoutTransaction() {

    Account account = createTestAccount(
            "interest.zero@example.com",
            "SAVINGS"
    );

    Long accountId = account.getAccountId();

    LocalDate month = YearMonth.now().atDay(1);

    InterestRecord result =
            interestService.processMonthlyInterest(
                    accountId, month
            );

    assertNotNull(result.getInterestRecordId());

    entityManager.flush();
    entityManager.clear();

    InterestRecord record = interestRecordRepository
            .findByAccount_AccountIdAndInterestMonth(
                    accountId, month
            ).orElseThrow();

    assertEquals(0, BigDecimal.ZERO
            .compareTo(record.getInterestAmount()));

    Account foundAccount = accountRepository
            .findById(accountId).orElseThrow();

    assertEquals(0, BigDecimal.ZERO
            .compareTo(foundAccount.getBalance()));

    String requestId = "INTEREST-" + accountId
            + "-" + YearMonth.from(month);

    assertTrue(bankingOperationRepository
            .findByRequestId(requestId).isEmpty());

    assertTrue(transactionRepository
            .findByAccount_AccountIdOrderByTransactionIdDesc(
                    accountId
            ).isEmpty());
}
@Test
void shouldRejectInterestForCurrentAccount() {

    Account account = createTestAccount(
            "interest.current@example.com",
            "CURRENT"
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> interestService.processMonthlyInterest(
                    account.getAccountId(),
                    YearMonth.now().atDay(1)
            )
    );

    assertEquals(
            "Interest is applicable to savings accounts only",
            exception.getMessage()
    );
}
@Test
void shouldRejectInterestForFrozenAccount() {

    Account account = createTestAccount(
            "interest.frozen@example.com",
            "SAVINGS"
    );

    Long accountId = account.getAccountId();

    entityManager.flush();

    entityManager.createNativeQuery(
            "UPDATE accounts SET status = 'FROZEN' " +
            "WHERE account_id = :accountId"
    )
    .setParameter("accountId", accountId)
    .executeUpdate();

    entityManager.clear();

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> interestService.processMonthlyInterest(
                    accountId,
                    YearMonth.now().atDay(1)
            )
    );

    assertEquals(
            "Account is not active",
            exception.getMessage()
    );
}
@Test
void shouldRejectFutureInterestMonth() {

    Account account = createTestAccount(
            "interest.future@example.com",
            "SAVINGS"
    );

    LocalDate futureMonth =
            YearMonth.now().plusMonths(1).atDay(1);

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> interestService.processMonthlyInterest(
                    account.getAccountId(),
                    futureMonth
            )
    );

    assertEquals(
            "Cannot process interest for a future month",
            exception.getMessage()
    );
}
@Test
void shouldRejectInvalidInterestMonth() {

    Account account = createTestAccount(
            "interest.invalidmonth@example.com",
            "SAVINGS"
    );

    LocalDate invalidMonth =
            YearMonth.now().atDay(15);

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> interestService.processMonthlyInterest(
                    account.getAccountId(),
                    invalidMonth
            )
    );

    assertEquals(
            "Interest month must be the first day of a month",
            exception.getMessage()
    );
}
}