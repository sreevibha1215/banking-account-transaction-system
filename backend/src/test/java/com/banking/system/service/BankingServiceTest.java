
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
@Test
void shouldTransferSuccessfully() {

    Account sender = createTestAccount(
            "transfer.sender@example.com"
    );

    Account receiver = createTestAccount(
            "transfer.receiver@example.com"
    );

    bankingService.deposit(
            "TEST-TRF-FUND-001-A",
            sender.getAccountId(),
            new BigDecimal("10000.00")
    );

    bankingService.deposit(
            "TEST-TRF-FUND-001-B",
            receiver.getAccountId(),
            new BigDecimal("5000.00")
    );

    List<Transaction> result = bankingService.transfer(
            "TEST-TRF-001",
            sender.getAccountId(),
            receiver.getAccountId(),
            new BigDecimal("3000.00")
    );

    assertEquals(2, result.size());

    entityManager.flush();
    entityManager.clear();

    Account foundSender = accountRepository
            .findById(sender.getAccountId())
            .orElseThrow();

    Account foundReceiver = accountRepository
            .findById(receiver.getAccountId())
            .orElseThrow();

    assertEquals(
            0,
            new BigDecimal("7000.00")
                    .compareTo(foundSender.getBalance())
    );

    assertEquals(
            0,
            new BigDecimal("8000.00")
                    .compareTo(foundReceiver.getBalance())
    );

    assertEquals(
            0,
            new BigDecimal("15000.00").compareTo(
                    foundSender.getBalance()
                            .add(foundReceiver.getBalance())
            )
    );

    BankingOperation operation = bankingOperationRepository
            .findByRequestId("TEST-TRF-001")
            .orElseThrow();

    assertEquals("TRANSFER", operation.getOperationType());
    assertEquals("SUCCESS", operation.getStatus());
    assertNotNull(operation.getCompletedAt());

    List<Transaction> transactions =
            transactionRepository.findByOperation_OperationId(
                    operation.getOperationId()
            );

    assertEquals(2, transactions.size());

    Transaction debit = transactions.stream()
            .filter(t -> "DEBIT".equals(t.getTransactionType()))
            .findFirst()
            .orElseThrow();

    Transaction credit = transactions.stream()
            .filter(t -> "CREDIT".equals(t.getTransactionType()))
            .findFirst()
            .orElseThrow();

    assertEquals(
            sender.getAccountId(),
            debit.getAccount().getAccountId()
    );

    assertEquals(
            receiver.getAccountId(),
            credit.getAccount().getAccountId()
    );

    assertEquals(0, new BigDecimal("3000.00")
            .compareTo(debit.getAmount()));

    assertEquals(0, new BigDecimal("3000.00")
            .compareTo(credit.getAmount()));

    assertEquals(0, new BigDecimal("7000.00")
            .compareTo(debit.getBalanceAfter()));

    assertEquals(0, new BigDecimal("8000.00")
            .compareTo(credit.getBalanceAfter()));

    assertEquals(debit.getTransactionId(),
            result.get(0).getTransactionId());

    assertEquals(credit.getTransactionId(),
            result.get(1).getTransactionId());
}
@Test
void shouldTransferFromHigherToLowerAccountId() {

    Account receiver = createTestAccount(
            "transfer.reverse.receiver@example.com"
    );

    Account sender = createTestAccount(
            "transfer.reverse.sender@example.com"
    );

    assertTrue(
            sender.getAccountId() > receiver.getAccountId()
    );

    bankingService.deposit(
            "TEST-TRF-FUND-002",
            sender.getAccountId(),
            new BigDecimal("5000.00")
    );

    bankingService.transfer(
            "TEST-TRF-002",
            sender.getAccountId(),
            receiver.getAccountId(),
            new BigDecimal("2000.00")
    );

    entityManager.flush();
    entityManager.clear();

    Account foundSender = accountRepository
            .findById(sender.getAccountId())
            .orElseThrow();

    Account foundReceiver = accountRepository
            .findById(receiver.getAccountId())
            .orElseThrow();

    assertEquals(0, new BigDecimal("3000.00")
            .compareTo(foundSender.getBalance()));

    assertEquals(0, new BigDecimal("2000.00")
            .compareTo(foundReceiver.getBalance()));
}
@Test
void shouldPreventDuplicateTransfer() {

    Account sender = createTestAccount(
            "transfer.duplicate.sender@example.com"
    );

    Account receiver = createTestAccount(
            "transfer.duplicate.receiver@example.com"
    );

    bankingService.deposit(
            "TEST-TRF-FUND-003",
            sender.getAccountId(),
            new BigDecimal("5000.00")
    );

    List<Transaction> firstResult = bankingService.transfer(
            "TEST-TRF-003",
            sender.getAccountId(),
            receiver.getAccountId(),
            new BigDecimal("1000.00")
    );

    entityManager.flush();
    entityManager.clear();

    List<Transaction> secondResult = bankingService.transfer(
            "TEST-TRF-003",
            sender.getAccountId(),
            receiver.getAccountId(),
            new BigDecimal("1000.00")
    );

    assertEquals(2, firstResult.size());
    assertEquals(2, secondResult.size());

    assertEquals(
            firstResult.get(0).getTransactionId(),
            secondResult.get(0).getTransactionId()
    );

    assertEquals(
            firstResult.get(1).getTransactionId(),
            secondResult.get(1).getTransactionId()
    );

    entityManager.flush();
    entityManager.clear();

    Account foundSender = accountRepository
            .findById(sender.getAccountId())
            .orElseThrow();

    Account foundReceiver = accountRepository
            .findById(receiver.getAccountId())
            .orElseThrow();

    assertEquals(0, new BigDecimal("4000.00")
            .compareTo(foundSender.getBalance()));

    assertEquals(0, new BigDecimal("1000.00")
            .compareTo(foundReceiver.getBalance()));

    BankingOperation operation = bankingOperationRepository
            .findByRequestId("TEST-TRF-003")
            .orElseThrow();

    assertEquals(
            2,
            transactionRepository.findByOperation_OperationId(
                    operation.getOperationId()
            ).size()
    );
}
@Test
void shouldRejectSameAccountTransfer() {

    Account account = createTestAccount(
            "transfer.same@example.com"
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.transfer(
                    "TEST-TRF-004",
                    account.getAccountId(),
                    account.getAccountId(),
                    new BigDecimal("1000.00")
            )
    );

    assertEquals(
            "Cannot transfer to the same account",
            exception.getMessage()
    );
}
@Test
void shouldRejectTransferWithInsufficientBalance() {

    Account sender = createTestAccount(
            "transfer.insufficient.sender@example.com"
    );

    Account receiver = createTestAccount(
            "transfer.insufficient.receiver@example.com"
    );

    bankingService.deposit(
            "TEST-TRF-FUND-005",
            sender.getAccountId(),
            new BigDecimal("1000.00")
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.transfer(
                    "TEST-TRF-005",
                    sender.getAccountId(),
                    receiver.getAccountId(),
                    new BigDecimal("2000.00")
            )
    );

    assertEquals(
            "Insufficient balance",
            exception.getMessage()
    );
}
@Test
void shouldRejectTransferWithDifferentAmount() {

    Account sender = createTestAccount(
            "transfer.conflict.sender@example.com"
    );

    Account receiver = createTestAccount(
            "transfer.conflict.receiver@example.com"
    );

    bankingService.deposit(
            "TEST-TRF-FUND-006",
            sender.getAccountId(),
            new BigDecimal("5000.00")
    );

    bankingService.transfer(
            "TEST-TRF-006",
            sender.getAccountId(),
            receiver.getAccountId(),
            new BigDecimal("1000.00")
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.transfer(
                    "TEST-TRF-006",
                    sender.getAccountId(),
                    receiver.getAccountId(),
                    new BigDecimal("2000.00")
            )
    );

    assertEquals(
            "Request ID already used with different details",
            exception.getMessage()
    );
}
@Test
void shouldRejectReversedTransferWithSameRequestId() {

    Account sender = createTestAccount(
            "transfer.reversed.sender@example.com"
    );

    Account receiver = createTestAccount(
            "transfer.reversed.receiver@example.com"
    );

    bankingService.deposit(
            "TEST-TRF-FUND-007",
            sender.getAccountId(),
            new BigDecimal("5000.00")
    );

    bankingService.transfer(
            "TEST-TRF-007",
            sender.getAccountId(),
            receiver.getAccountId(),
            new BigDecimal("1000.00")
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> bankingService.transfer(
                    "TEST-TRF-007",
                    receiver.getAccountId(),
                    sender.getAccountId(),
                    new BigDecimal("1000.00")
            )
    );

    assertEquals(
            "Request ID already used with different details",
            exception.getMessage()
    );
}
}
