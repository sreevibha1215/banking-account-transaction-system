package com.banking.system.service;
import com.banking.system.entity.Transaction;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import com.banking.system.entity.Account;
import com.banking.system.exception.BusinessException;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.BankingOperationRepository;
import com.banking.system.repository.TransactionRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BankingTransactionTest {

    @Autowired
    private BankingService bankingService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankingOperationRepository bankingOperationRepository;

    @Autowired
    private TransactionRepository transactionRepository;
    @Test
    void shouldRollbackFailedDeposit() {

        String accountNumber = "TEST" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        String requestId = "TEST-ROLLBACK-" + UUID.randomUUID();

        Account account = new Account(
                accountNumber,
                "SAVINGS",
                "INDIVIDUAL"
        );

        account.credit(
                new BigDecimal("99999999999999999.99")
        );

        account = accountRepository.saveAndFlush(account);

        Long accountId = account.getAccountId();

        try {

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> bankingService.deposit(
                            requestId,
                            accountId,
                            new BigDecimal("0.01")
                    )
            );

            assertEquals(
                    "Account balance limit exceeded",
                    exception.getMessage()
            );

            Account foundAccount = accountRepository
                    .findById(accountId)
                    .orElseThrow();

            assertEquals(
                    0,
                    new BigDecimal("99999999999999999.99")
                            .compareTo(foundAccount.getBalance())
            );

            assertTrue(
                    bankingOperationRepository
                            .findByRequestId(requestId)
                            .isEmpty()
            );

            assertTrue(
                    transactionRepository
                            .findByAccount_AccountIdOrderByTransactionIdDesc(
                                    accountId
                            )
                            .isEmpty()
            );

        } finally {

            transactionRepository.deleteAll(
                    transactionRepository
                            .findByAccount_AccountIdOrderByTransactionIdDesc(
                                    accountId
                            )
            );

            bankingOperationRepository
                    .findByRequestId(requestId)
                    .ifPresent(bankingOperationRepository::delete);

            accountRepository.deleteById(accountId);
        }
    }
        private void verifyConcurrentDeposits(
            boolean duplicateRequest
    ) throws Exception {

        String accountNumber = "TEST" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        String firstRequestId =
                "TEST-CONCURRENT-" + UUID.randomUUID();

        String secondRequestId = duplicateRequest
                ? firstRequestId
                : "TEST-CONCURRENT-" + UUID.randomUUID();

        Account account = accountRepository.saveAndFlush(
                new Account(
                        accountNumber,
                        "SAVINGS",
                        "INDIVIDUAL"
                )
        );

        Long accountId = account.getAccountId();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {

            Future<Long> firstResult = executor.submit(() -> {

                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }

                Transaction transaction = bankingService.deposit(
                        firstRequestId,
                        accountId,
                        new BigDecimal("1000.00")
                );

                return transaction.getTransactionId();
            });

            Future<Long> secondResult = executor.submit(() -> {

                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Start timeout");
                }

                Transaction transaction = bankingService.deposit(
                        secondRequestId,
                        accountId,
                        new BigDecimal("1000.00")
                );

                return transaction.getTransactionId();
            });

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            Long firstId = firstResult.get(20, TimeUnit.SECONDS);
            Long secondId = secondResult.get(20, TimeUnit.SECONDS);

            Account foundAccount = accountRepository
                    .findById(accountId)
                    .orElseThrow();

            BigDecimal expectedBalance = duplicateRequest
                    ? new BigDecimal("1000.00")
                    : new BigDecimal("2000.00");

            assertEquals(
                    0,
                    expectedBalance.compareTo(
                            foundAccount.getBalance()
                    )
            );

            assertEquals(
                    duplicateRequest ? 1 : 2,
                    transactionRepository
                            .findByAccount_AccountIdOrderByTransactionIdDesc(
                                    accountId
                            )
                            .size()
            );

            if (duplicateRequest) {
                assertEquals(firstId, secondId);
            } else {
                assertNotEquals(firstId, secondId);
            }

        } finally {

            start.countDown();
            executor.shutdownNow();

            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Workers did not terminate; cleanup unsafe"
                );
            }

            transactionRepository.deleteAll(
                    transactionRepository
                            .findByAccount_AccountIdOrderByTransactionIdDesc(
                                    accountId
                            )
            );

            bankingOperationRepository
                    .findByRequestId(firstRequestId)
                    .ifPresent(bankingOperationRepository::delete);

            bankingOperationRepository
                    .findByRequestId(secondRequestId)
                    .ifPresent(bankingOperationRepository::delete);

            accountRepository.deleteById(accountId);
        }
    }
        @Test
    void shouldHandleConcurrentDeposits() throws Exception {
        verifyConcurrentDeposits(false);
    }

    @Test
    void shouldPreventConcurrentDuplicateDeposits() throws Exception {
        verifyConcurrentDeposits(true);
    }
    @Test
void shouldRollbackFailedWithdrawal() {

    String accountNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    String requestId = "TEST-WD-ROLLBACK-" + UUID.randomUUID();

    Account account = new Account(
            accountNumber, "SAVINGS", "INDIVIDUAL"
    );

    account.credit(new BigDecimal("1000.00"));

    Account savedAccount = accountRepository.saveAndFlush(account);

    Long accountId = savedAccount.getAccountId();

    try {

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.withdraw(
                        requestId,
                        accountId,
                        new BigDecimal("1500.00")
                )
        );

        assertEquals("Insufficient balance", exception.getMessage());

        Account foundAccount = accountRepository
                .findById(accountId)
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("1000.00")
                        .compareTo(foundAccount.getBalance())
        );

        assertTrue(
                bankingOperationRepository
                        .findByRequestId(requestId).isEmpty()
        );

        assertTrue(
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                accountId
                        ).isEmpty()
        );

    } finally {

        transactionRepository.deleteAll(
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                accountId
                        )
        );

        bankingOperationRepository.findByRequestId(requestId)
                .ifPresent(bankingOperationRepository::delete);

        accountRepository.deleteById(accountId);
    }
}
@Test
void shouldPreventConcurrentOverspending() throws Exception {

    String accountNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    String firstRequestId = "TEST-WD-CONCURRENT-" + UUID.randomUUID();
    String secondRequestId = "TEST-WD-CONCURRENT-" + UUID.randomUUID();

    Account account = new Account(
            accountNumber, "SAVINGS", "INDIVIDUAL"
    );

    account.credit(new BigDecimal("5000.00"));

    Long accountId = accountRepository
            .saveAndFlush(account).getAccountId();

    ExecutorService executor = Executors.newFixedThreadPool(2);

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    try {

        Future<Boolean> first = executor.submit(() ->
                attemptWithdrawal(
                        firstRequestId, accountId, ready, start
                )
        );

        Future<Boolean> second = executor.submit(() ->
                attemptWithdrawal(
                        secondRequestId, accountId, ready, start
                )
        );

        assertTrue(ready.await(10, TimeUnit.SECONDS));

        start.countDown();

        boolean firstSuccess = first.get(20, TimeUnit.SECONDS);
        boolean secondSuccess = second.get(20, TimeUnit.SECONDS);

        assertTrue(firstSuccess ^ secondSuccess);

        Account foundAccount = accountRepository
                .findById(accountId)
                .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("1000.00")
                        .compareTo(foundAccount.getBalance())
        );

        var transactions = transactionRepository
                .findByAccount_AccountIdOrderByTransactionIdDesc(
                        accountId
                );

        assertEquals(1, transactions.size());
        assertEquals("DEBIT", transactions.get(0).getTransactionType());

        String successfulRequestId =
                firstSuccess ? firstRequestId : secondRequestId;

        String failedRequestId =
                firstSuccess ? secondRequestId : firstRequestId;

        assertEquals(
                "SUCCESS",
                bankingOperationRepository
                        .findByRequestId(successfulRequestId)
                        .orElseThrow().getStatus()
        );

        assertTrue(
                bankingOperationRepository
                        .findByRequestId(failedRequestId).isEmpty()
        );

    } finally {

        start.countDown();

        executor.shutdownNow();

        if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Workers did not terminate; cleanup unsafe"
            );
        }

        transactionRepository.deleteAll(
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                accountId
                        )
        );

        bankingOperationRepository.findByRequestId(firstRequestId)
                .ifPresent(bankingOperationRepository::delete);

        bankingOperationRepository.findByRequestId(secondRequestId)
                .ifPresent(bankingOperationRepository::delete);

        accountRepository.deleteById(accountId);
    }
}
private boolean attemptWithdrawal(
        String requestId,
        Long accountId,
        CountDownLatch ready,
        CountDownLatch start) throws InterruptedException {

    ready.countDown();

    if (!start.await(10, TimeUnit.SECONDS)) {
        throw new IllegalStateException("Start signal timed out");
    }

    try {

        bankingService.withdraw(
                requestId,
                accountId,
                new BigDecimal("4000.00")
        );

        return true;

    } catch (BusinessException exception) {

        assertEquals(
                "Insufficient balance",
                exception.getMessage()
        );

        return false;
    }
}
}