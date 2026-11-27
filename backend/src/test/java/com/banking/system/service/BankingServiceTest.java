
package com.banking.system.service;

import com.banking.system.entity.Account;
import com.banking.system.entity.Customer;
import com.banking.system.entity.BankingOperation;
import com.banking.system.entity.Transaction;
import com.banking.system.exception.BusinessException;

import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankingOperationRepository;
import com.banking.system.repository.TransactionRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BankingServiceTest {

    @Autowired
    private BankingService bankingService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankingOperationRepository bankingOperationRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private EntityManager entityManager;

    private Account createTestAccount(String email) {

        Customer customer = customerService.registerCustomer(
                "Test Customer",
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
    void shouldDepositSuccessfully() {

        Account account = createTestAccount(
                "deposit.success@example.com"
        );

        Transaction transaction = bankingService.deposit(
                "TEST-DEP-001",
                account.getAccountId(),
                new BigDecimal("5000.00")
        );

        assertNotNull(transaction.getTransactionId());

        entityManager.flush();
        entityManager.clear();

        Account foundAccount = accountRepository
                .findById(account.getAccountId())
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("5000.00")
                        .compareTo(foundAccount.getBalance())
        );

        BankingOperation operation = bankingOperationRepository
                .findByRequestId("TEST-DEP-001")
                .orElseThrow();

        assertEquals("DEPOSIT", operation.getOperationType());
        assertEquals("SUCCESS", operation.getStatus());
        assertNotNull(operation.getCompletedAt());

        List<Transaction> transactions =
                transactionRepository.findByOperation_OperationId(
                        operation.getOperationId()
                );

        assertEquals(1, transactions.size());

        Transaction foundTransaction = transactions.get(0);

        assertEquals(
                transaction.getTransactionId(),
                foundTransaction.getTransactionId()
        );

        assertEquals(
                account.getAccountId(),
                foundTransaction.getAccount().getAccountId()
        );

        assertEquals(
                "CREDIT",
                foundTransaction.getTransactionType()
        );

        assertEquals(
                0,
                new BigDecimal("5000.00")
                        .compareTo(foundTransaction.getAmount())
        );

        assertEquals(
                0,
                new BigDecimal("5000.00")
                        .compareTo(foundTransaction.getBalanceAfter())
        );
    }

    @Test
    void shouldPreventDuplicateDeposit() {

        Account account = createTestAccount(
                "deposit.duplicate@example.com"
        );

        Transaction firstTransaction = bankingService.deposit(
                "TEST-DEP-002",
                account.getAccountId(),
                new BigDecimal("2000.00")
        );

        entityManager.flush();
        entityManager.clear();

        Transaction secondTransaction = bankingService.deposit(
                "TEST-DEP-002",
                account.getAccountId(),
                new BigDecimal("2000.00")
        );

        assertEquals(
                firstTransaction.getTransactionId(),
                secondTransaction.getTransactionId()
        );

        entityManager.flush();
        entityManager.clear();

        Account foundAccount = accountRepository
                .findById(account.getAccountId())
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("2000.00")
                        .compareTo(foundAccount.getBalance())
        );

        BankingOperation operation = bankingOperationRepository
                .findByRequestId("TEST-DEP-002")
                .orElseThrow();

        List<Transaction> transactions =
                transactionRepository.findByOperation_OperationId(
                        operation.getOperationId()
                );

        assertEquals(1, transactions.size());
    }
    @Test
    void shouldRejectZeroAmount() {

        Account account = createTestAccount(
                "deposit.zero@example.com"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-003",
                        account.getAccountId(),
                        BigDecimal.ZERO
                )
        );

        assertEquals("Invalid amount", exception.getMessage());
    }
        @Test
    void shouldRejectNegativeAmount() {

        Account account = createTestAccount(
                "deposit.negative@example.com"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-004",
                        account.getAccountId(),
                        new BigDecimal("-500.00")
                )
        );

        assertEquals("Invalid amount", exception.getMessage());
    }
        @Test
    void shouldRejectInvalidDecimalPrecision() {

        Account account = createTestAccount(
                "deposit.precision@example.com"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-005",
                        account.getAccountId(),
                        new BigDecimal("500.125")
                )
        );

        assertEquals("Invalid amount", exception.getMessage());
    }
        @Test
    void shouldRejectUnknownAccount() {

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-006",
                        Long.MAX_VALUE,
                        new BigDecimal("1000.00")
                )
        );

        assertEquals("Account not found", exception.getMessage());
    }
        @Test
    void shouldRejectDuplicateRequestWithDifferentAmount() {

        Account account = createTestAccount(
                "deposit.conflict.amount@example.com"
        );

        bankingService.deposit(
                "TEST-DEP-007",
                account.getAccountId(),
                new BigDecimal("1000.00")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-007",
                        account.getAccountId(),
                        new BigDecimal("2000.00")
                )
        );

        assertEquals(
                "Request ID already used with different details",
                exception.getMessage()
        );
    }
        @Test
    void shouldRejectDuplicateRequestWithDifferentAccount() {

        Account firstAccount = createTestAccount(
                "deposit.conflict.first@example.com"
        );

        Account secondAccount = createTestAccount(
                "deposit.conflict.second@example.com"
        );

        bankingService.deposit(
                "TEST-DEP-008",
                firstAccount.getAccountId(),
                new BigDecimal("1000.00")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-008",
                        secondAccount.getAccountId(),
                        new BigDecimal("1000.00")
                )
        );

        assertEquals(
                "Request ID already used with different details",
                exception.getMessage()
        );
    }
        @Test
    void shouldRejectAmountAboveLimit() {

        Account account = createTestAccount(
                "deposit.limit@example.com"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-009",
                        account.getAccountId(),
                        new BigDecimal("100000000000000000.00")
                )
        );

        assertEquals(
                "Amount limit exceeded",
                exception.getMessage()
        );
    }
        @Test
    void shouldRejectBalanceOverflow() {

        Account account = createTestAccount(
                "deposit.overflow@example.com"
        );

        bankingService.deposit(
                "TEST-DEP-010-A",
                account.getAccountId(),
                new BigDecimal("99999999999999999.99")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-010-B",
                        account.getAccountId(),
                        new BigDecimal("0.01")
                )
        );

        assertEquals(
                "Account balance limit exceeded",
                exception.getMessage()
        );
    }
        @Test
    void shouldRejectDepositIntoFrozenAccount() {

        Account account = createTestAccount(
                "deposit.frozen@example.com"
        );

        entityManager.flush();

        entityManager.createNativeQuery(
                "UPDATE accounts SET status = 'FROZEN' "
                + "WHERE account_id = :accountId"
        )
        .setParameter("accountId", account.getAccountId())
        .executeUpdate();

        entityManager.clear();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-011",
                        account.getAccountId(),
                        new BigDecimal("1000.00")
                )
        );

        assertEquals(
                "Account is not active",
                exception.getMessage()
        );
    }
        @Test
    void shouldRejectDepositIntoClosedAccount() {

        Account account = createTestAccount(
                "deposit.closed@example.com"
        );

        entityManager.flush();

        entityManager.createNativeQuery(
                "UPDATE accounts SET status = 'CLOSED' "
                + "WHERE account_id = :accountId"
        )
        .setParameter("accountId", account.getAccountId())
        .executeUpdate();

        entityManager.clear();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.deposit(
                        "TEST-DEP-012",
                        account.getAccountId(),
                        new BigDecimal("1000.00")
                )
        );

        assertEquals(
                "Account is not active",
                exception.getMessage()
        );
    }
    @Test
void shouldWithdrawSuccessfully() {

    Account account = createTestAccount(
            "withdraw.success@example.com"
    );

    bankingService.deposit(
            "TEST-WD-FUND-001",
            account.getAccountId(),
            new BigDecimal("5000.00")
    );

    Transaction transaction = bankingService.withdraw(
            "TEST-WD-001",
            account.getAccountId(),
            new BigDecimal("1500.00")
    );

    assertNotNull(transaction.getTransactionId());

    entityManager.flush();
    entityManager.clear();

    Account foundAccount = accountRepository
            .findById(account.getAccountId())
            .orElseThrow();

    assertEquals(
            0,
            new BigDecimal("3500.00")
                    .compareTo(foundAccount.getBalance())
    );

    BankingOperation operation = bankingOperationRepository
            .findByRequestId("TEST-WD-001")
            .orElseThrow();

    assertEquals("WITHDRAWAL", operation.getOperationType());
    assertEquals("SUCCESS", operation.getStatus());
    assertNotNull(operation.getCompletedAt());

    List<Transaction> transactions =
            transactionRepository.findByOperation_OperationId(
                    operation.getOperationId()
            );

    assertEquals(1, transactions.size());

    Transaction foundTransaction = transactions.get(0);

    assertEquals(
            transaction.getTransactionId(),
            foundTransaction.getTransactionId()
    );

    assertEquals(
            account.getAccountId(),
            foundTransaction.getAccount().getAccountId()
    );

    assertEquals("DEBIT", foundTransaction.getTransactionType());

    assertEquals(
            0,
            new BigDecimal("1500.00")
                    .compareTo(foundTransaction.getAmount())
    );

    assertEquals(
            0,
            new BigDecimal("3500.00")
                    .compareTo(foundTransaction.getBalanceAfter())
    );
}
@Test
void shouldWithdrawEntireBalance() {

    Account account = createTestAccount(
            "withdraw.full@example.com"
    );

    bankingService.deposit(
            "TEST-WD-FUND-002",
            account.getAccountId(),
            new BigDecimal("2000.00")
    );

    bankingService.withdraw(
            "TEST-WD-002",
            account.getAccountId(),
            new BigDecimal("2000.00")
    );

    entityManager.flush();
    entityManager.clear();

    Account foundAccount = accountRepository
            .findById(account.getAccountId())
            .orElseThrow();

    assertEquals(
            0,
            BigDecimal.ZERO.compareTo(foundAccount.getBalance())
    );
}
@Test
void shouldRejectInsufficientBalance() {

    Account account = createTestAccount(
            "withdraw.insufficient@example.com"
    );

    bankingService.deposit(
            "TEST-WD-FUND-003",
            account.getAccountId(),
            new BigDecimal("1000.00")
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.withdraw(
                    "TEST-WD-003",
                    account.getAccountId(),
                    new BigDecimal("1500.00")
            )
    );

    assertEquals(
            "Insufficient balance",
            exception.getMessage()
    );
}
@Test
void shouldPreventDuplicateWithdrawal() {

    Account account = createTestAccount(
            "withdraw.duplicate@example.com"
    );

    bankingService.deposit(
            "TEST-WD-FUND-004",
            account.getAccountId(),
            new BigDecimal("5000.00")
    );

    Transaction firstTransaction = bankingService.withdraw(
            "TEST-WD-004",
            account.getAccountId(),
            new BigDecimal("1000.00")
    );

    entityManager.flush();
    entityManager.clear();

    Transaction secondTransaction = bankingService.withdraw(
            "TEST-WD-004",
            account.getAccountId(),
            new BigDecimal("1000.00")
    );

    assertEquals(
            firstTransaction.getTransactionId(),
            secondTransaction.getTransactionId()
    );

    entityManager.flush();
    entityManager.clear();

    Account foundAccount = accountRepository
            .findById(account.getAccountId())
            .orElseThrow();

    assertEquals(
            0,
            new BigDecimal("4000.00")
                    .compareTo(foundAccount.getBalance())
    );

    BankingOperation operation = bankingOperationRepository
            .findByRequestId("TEST-WD-004")
            .orElseThrow();

    assertEquals(
            1,
            transactionRepository.findByOperation_OperationId(
                    operation.getOperationId()
            ).size()
    );
}
@Test
void shouldRejectWithdrawalWithDifferentAmount() {

    Account account = createTestAccount(
            "withdraw.conflict@example.com"
    );

    bankingService.deposit(
            "TEST-WD-FUND-005",
            account.getAccountId(),
            new BigDecimal("5000.00")
    );

    bankingService.withdraw(
            "TEST-WD-005",
            account.getAccountId(),
            new BigDecimal("1000.00")
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.withdraw(
                    "TEST-WD-005",
                    account.getAccountId(),
                    new BigDecimal("2000.00")
            )
    );

    assertEquals(
            "Request ID already used with different details",
            exception.getMessage()
    );
}
@Test
void shouldRejectDepositRequestIdForWithdrawal() {

    Account account = createTestAccount(
            "withdraw.operation@example.com"
    );

    bankingService.deposit(
            "TEST-WD-006",
            account.getAccountId(),
            new BigDecimal("5000.00")
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.withdraw(
                    "TEST-WD-006",
                    account.getAccountId(),
                    new BigDecimal("5000.00")
            )
    );

    assertEquals(
            "Request ID already used for another operation",
            exception.getMessage()
    );
}
@Test
void shouldRejectNegativeWithdrawalAmount() {

    Account account = createTestAccount(
            "withdraw.negative@example.com"
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.withdraw(
                    "TEST-WD-007",
                    account.getAccountId(),
                    new BigDecimal("-500.00")
            )
    );

    assertEquals(
            "Invalid amount",
            exception.getMessage()
    );
}
@Test
void shouldRejectWithdrawalFromFrozenAccount() {

    Account account = createTestAccount(
            "withdraw.frozen@example.com"
    );

    bankingService.deposit(
            "TEST-WD-FUND-008",
            account.getAccountId(),
            new BigDecimal("5000.00")
    );

    entityManager.flush();

    entityManager.createNativeQuery(
            "UPDATE accounts SET status = 'FROZEN' " +
            "WHERE account_id = :accountId"
    )
    .setParameter("accountId", account.getAccountId())
    .executeUpdate();

    entityManager.clear();

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.withdraw(
                    "TEST-WD-008",
                    account.getAccountId(),
                    new BigDecimal("1000.00")
            )
    );

    assertEquals(
            "Account is not active",
            exception.getMessage()
    );
}
}
