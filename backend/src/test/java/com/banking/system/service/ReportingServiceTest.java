package com.banking.system.service;

import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.entity.Transaction;
import com.banking.system.entity.InterestRecord;
import com.banking.system.dto.TransactionSummary;
import com.banking.system.exception.BusinessException;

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
class ReportingServiceTest {

    @Autowired
    private ReportingService reportingService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private BankingService bankingService;

    @Autowired
    private InterestService interestService;

    @Autowired
    private EntityManager entityManager;

    private Account createTestAccount(String email) {

        Customer customer = customerService.registerCustomer(
                "Reporting Test Customer",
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
                "SAVINGS"
        );
    }
@Test
void shouldReturnCorrectAccountBalance() {

    Account account = createTestAccount(
            "report.balance@example.com"
    );

    Long accountId = account.getAccountId();

    bankingService.deposit(
            "TEST-REPORT-BAL-001",
            accountId,
            new BigDecimal("50000.00")
    );

    bankingService.withdraw(
            "TEST-REPORT-BAL-002",
            accountId,
            new BigDecimal("10000.00")
    );

    entityManager.flush();
    entityManager.clear();

    BigDecimal balance =
            reportingService.getAccountBalance(accountId);

    assertEquals(0, new BigDecimal("40000.00")
            .compareTo(balance));
}
@Test
void shouldReturnTransactionHistoryInDescendingOrder() {

    Account account = createTestAccount(
            "report.history@example.com"
    );

    Long accountId = account.getAccountId();

    Transaction deposit = bankingService.deposit(
            "TEST-REPORT-HIST-001",
            accountId,
            new BigDecimal("30000.00")
    );

    Transaction withdrawal = bankingService.withdraw(
            "TEST-REPORT-HIST-002",
            accountId,
            new BigDecimal("5000.00")
    );

    entityManager.flush();
    entityManager.clear();

    List<Transaction> history =
            reportingService.getTransactionHistory(accountId);

    assertEquals(2, history.size());

    assertEquals(
            withdrawal.getTransactionId(),
            history.get(0).getTransactionId()
    );

    assertEquals(
            deposit.getTransactionId(),
            history.get(1).getTransactionId()
    );

    assertEquals("DEBIT",
            history.get(0).getTransactionType());

    assertEquals("CREDIT",
            history.get(1).getTransactionType());

    assertEquals(0, new BigDecimal("25000.00")
            .compareTo(history.get(0).getBalanceAfter()));
}
@Test
void shouldReturnInterestHistoryInDescendingOrder() {

    Account account = createTestAccount(
            "report.interest@example.com"
    );

    Long accountId = account.getAccountId();

    bankingService.deposit(
            "TEST-REPORT-INT-001",
            accountId,
            new BigDecimal("30000.00")
    );

    LocalDate previousMonth =
            YearMonth.now().minusMonths(1).atDay(1);

    LocalDate currentMonth =
            YearMonth.now().atDay(1);

    interestService.processMonthlyInterest(
            accountId, previousMonth
    );

    interestService.processMonthlyInterest(
            accountId, currentMonth
    );

    entityManager.flush();
    entityManager.clear();

    List<InterestRecord> history =
            reportingService.getInterestHistory(accountId);

    assertEquals(2, history.size());

    assertEquals(currentMonth,
            history.get(0).getInterestMonth());

    assertEquals(previousMonth,
            history.get(1).getInterestMonth());

    assertEquals(0, new BigDecimal("100.33")
            .compareTo(history.get(0).getInterestAmount()));

    assertEquals(0, new BigDecimal("100.00")
            .compareTo(history.get(1).getInterestAmount()));
}
@Test
void shouldCalculateCorrectTransactionSummary() {

    Account account = createTestAccount(
            "report.summary@example.com"
    );

    Long accountId = account.getAccountId();

    bankingService.deposit(
            "TEST-REPORT-SUM-001",
            accountId,
            new BigDecimal("40000.00")
    );

    bankingService.withdraw(
            "TEST-REPORT-SUM-002",
            accountId,
            new BigDecimal("10000.00")
    );

    interestService.processMonthlyInterest(
            accountId,
            YearMonth.now().atDay(1)
    );

    entityManager.flush();
    entityManager.clear();

    TransactionSummary summary =
            reportingService.getTransactionSummary(accountId);

    assertEquals(accountId, summary.accountId());

    assertEquals(3L, summary.transactionCount());

    assertEquals(0, new BigDecimal("40100.00")
            .compareTo(summary.totalCredits()));

    assertEquals(0, new BigDecimal("10000.00")
            .compareTo(summary.totalDebits()));

    assertEquals(0, new BigDecimal("30100.00")
            .compareTo(summary.netAmount()));
}
@Test
void shouldReturnEmptyReportsForNewAccount() {

    Account account = createTestAccount(
            "report.empty@example.com"
    );

    Long accountId = account.getAccountId();

    entityManager.flush();
    entityManager.clear();

    assertEquals(0, BigDecimal.ZERO.compareTo(
            reportingService.getAccountBalance(accountId)
    ));

    assertTrue(reportingService
            .getTransactionHistory(accountId).isEmpty());

    assertTrue(reportingService
            .getInterestHistory(accountId).isEmpty());

    TransactionSummary summary =
            reportingService.getTransactionSummary(accountId);

    assertEquals(accountId, summary.accountId());

    assertEquals(0L, summary.transactionCount());

    assertEquals(0, BigDecimal.ZERO
            .compareTo(summary.totalCredits()));

    assertEquals(0, BigDecimal.ZERO
            .compareTo(summary.totalDebits()));

    assertEquals(0, BigDecimal.ZERO
            .compareTo(summary.netAmount()));
}
@Test
void shouldRejectReportingForUnknownAccount() {

    Long accountId = Long.MAX_VALUE;

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> reportingService.getAccountBalance(accountId)
    );

    assertEquals(
            "Account not found",
            exception.getMessage()
    );

    assertThrows(
            BusinessException.class,
            () -> reportingService.getTransactionHistory(accountId)
    );

    assertThrows(
            BusinessException.class,
            () -> reportingService.getInterestHistory(accountId)
    );

    assertThrows(
            BusinessException.class,
            () -> reportingService.getTransactionSummary(accountId)
    );
}
@Test
void shouldRejectInvalidAccountId() {

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> reportingService.getAccountBalance(0L)
    );

    assertEquals(
            "Invalid account ID",
            exception.getMessage()
    );

    assertThrows(
            BusinessException.class,
            () -> reportingService.getAccountBalance(-1L)
    );

    assertThrows(
            BusinessException.class,
            () -> reportingService.getAccountBalance(null)
    );
}
@Test
void shouldKeepReportsIsolatedByAccount() {

    Account firstAccount = createTestAccount(
            "report.first@example.com"
    );

    Account secondAccount = createTestAccount(
            "report.second@example.com"
    );

    Long firstId = firstAccount.getAccountId();
    Long secondId = secondAccount.getAccountId();

    bankingService.deposit(
            "TEST-REPORT-ISO-001",
            firstId,
            new BigDecimal("30000.00")
    );

    bankingService.deposit(
            "TEST-REPORT-ISO-002",
            secondId,
            new BigDecimal("50000.00")
    );

    interestService.processMonthlyInterest(
            firstId,
            YearMonth.now().atDay(1)
    );

    entityManager.flush();
    entityManager.clear();

    assertEquals(0, new BigDecimal("30100.00")
            .compareTo(reportingService
                    .getAccountBalance(firstId)));

    assertEquals(0, new BigDecimal("50000.00")
            .compareTo(reportingService
                    .getAccountBalance(secondId)));

    assertEquals(2, reportingService
            .getTransactionHistory(firstId).size());

    assertEquals(1, reportingService
            .getTransactionHistory(secondId).size());

    assertEquals(1, reportingService
            .getInterestHistory(firstId).size());

    assertTrue(reportingService
            .getInterestHistory(secondId).isEmpty());

    TransactionSummary firstSummary =
            reportingService.getTransactionSummary(firstId);

    TransactionSummary secondSummary =
            reportingService.getTransactionSummary(secondId);

    assertEquals(2L, firstSummary.transactionCount());
    assertEquals(1L, secondSummary.transactionCount());

    assertEquals(0, new BigDecimal("30100.00")
            .compareTo(firstSummary.totalCredits()));

    assertEquals(0, new BigDecimal("50000.00")
            .compareTo(secondSummary.totalCredits()));
}
}