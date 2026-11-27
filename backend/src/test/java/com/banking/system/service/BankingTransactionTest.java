package com.banking.system.service;
import com.banking.system.entity.Transaction;
import com.banking.system.repository.InterestRecordRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import com.banking.system.entity.Account;
import com.banking.system.entity.BankingOperation;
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
private InterestService interestService;

@Autowired
private InterestRecordRepository interestRecordRepository;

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
@Test
void shouldRollbackTransferWhenReceiverCreditFails() {

    String senderNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    String receiverNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    String requestId = "TEST-TRF-ROLLBACK-" + UUID.randomUUID();

    BigDecimal maximumBalance =
            new BigDecimal("99999999999999999.99");

    Account sender = new Account(
            senderNumber, "SAVINGS", "INDIVIDUAL"
    );

    Account receiver = new Account(
            receiverNumber, "SAVINGS", "INDIVIDUAL"
    );

    sender.credit(new BigDecimal("5000.00"));
    receiver.credit(maximumBalance);

    Long senderId = accountRepository
            .saveAndFlush(sender).getAccountId();

    Long receiverId = accountRepository
            .saveAndFlush(receiver).getAccountId();

    try {

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bankingService.transfer(
                        requestId,
                        senderId,
                        receiverId,
                        new BigDecimal("1000.00")
                )
        );

        assertEquals(
                "Account balance limit exceeded",
                exception.getMessage()
        );

        Account foundSender = accountRepository
                .findById(senderId).orElseThrow();

        Account foundReceiver = accountRepository
                .findById(receiverId).orElseThrow();

        assertEquals(0, new BigDecimal("5000.00")
                .compareTo(foundSender.getBalance()));

        assertEquals(0, maximumBalance
                .compareTo(foundReceiver.getBalance()));

        assertTrue(bankingOperationRepository
                .findByRequestId(requestId).isEmpty());

        assertTrue(transactionRepository
                .findByAccount_AccountIdOrderByTransactionIdDesc(
                        senderId
                ).isEmpty());

        assertTrue(transactionRepository
                .findByAccount_AccountIdOrderByTransactionIdDesc(
                        receiverId
                ).isEmpty());

    } finally {

        transactionRepository.deleteAll(
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                senderId
                        )
        );

        transactionRepository.deleteAll(
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                receiverId
                        )
        );

        bankingOperationRepository.findByRequestId(requestId)
                .ifPresent(bankingOperationRepository::delete);

        accountRepository.deleteById(senderId);
        accountRepository.deleteById(receiverId);
    }
}
@Test
void shouldHandleConcurrentOppositeTransfers() throws Exception {

    String firstNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    String secondNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    String firstRequestId = "TEST-TRF-CONCURRENT-" + UUID.randomUUID();
    String secondRequestId = "TEST-TRF-CONCURRENT-" + UUID.randomUUID();

    Account firstAccount = new Account(
            firstNumber, "SAVINGS", "INDIVIDUAL"
    );

    Account secondAccount = new Account(
            secondNumber, "SAVINGS", "INDIVIDUAL"
    );

    firstAccount.credit(new BigDecimal("5000.00"));
    secondAccount.credit(new BigDecimal("5000.00"));

    Long firstId = accountRepository
            .saveAndFlush(firstAccount).getAccountId();

    Long secondId = accountRepository
            .saveAndFlush(secondAccount).getAccountId();

    ExecutorService executor = Executors.newFixedThreadPool(2);

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    try {

        Future<Integer> first = executor.submit(() -> {

            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start timed out");
            }

            return bankingService.transfer(
                    firstRequestId,
                    firstId,
                    secondId,
                    new BigDecimal("1000.00")
            ).size();
        });

        Future<Integer> second = executor.submit(() -> {

            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start timed out");
            }

            return bankingService.transfer(
                    secondRequestId,
                    secondId,
                    firstId,
                    new BigDecimal("500.00")
            ).size();
        });

        assertTrue(ready.await(10, TimeUnit.SECONDS));

        start.countDown();

        assertEquals(2, first.get(20, TimeUnit.SECONDS).intValue());
        assertEquals(2, second.get(20, TimeUnit.SECONDS).intValue());

        Account foundFirst = accountRepository
                .findById(firstId).orElseThrow();

        Account foundSecond = accountRepository
                .findById(secondId).orElseThrow();

        assertEquals(0, new BigDecimal("4500.00")
                .compareTo(foundFirst.getBalance()));

        assertEquals(0, new BigDecimal("5500.00")
                .compareTo(foundSecond.getBalance()));

        assertEquals(0, new BigDecimal("10000.00")
                .compareTo(foundFirst.getBalance()
                        .add(foundSecond.getBalance())));

        assertEquals(2, transactionRepository
                .findByAccount_AccountIdOrderByTransactionIdDesc(
                        firstId
                ).size());

        assertEquals(2, transactionRepository
                .findByAccount_AccountIdOrderByTransactionIdDesc(
                        secondId
                ).size());

        assertEquals("SUCCESS", bankingOperationRepository
                .findByRequestId(firstRequestId)
                .orElseThrow().getStatus());

        assertEquals("SUCCESS", bankingOperationRepository
                .findByRequestId(secondRequestId)
                .orElseThrow().getStatus());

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
                                firstId
                        )
        );

        transactionRepository.deleteAll(
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                secondId
                        )
        );

        bankingOperationRepository.findByRequestId(firstRequestId)
                .ifPresent(bankingOperationRepository::delete);

        bankingOperationRepository.findByRequestId(secondRequestId)
                .ifPresent(bankingOperationRepository::delete);

        accountRepository.deleteById(firstId);
        accountRepository.deleteById(secondId);
    }
}
@Test
void shouldRollbackFailedInterestCredit() {

    String accountNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    BigDecimal maximumBalance =
            new BigDecimal("99999999999999999.99");

    LocalDate month = YearMonth.now().atDay(1);

    Account account = new Account(
            accountNumber, "SAVINGS", "INDIVIDUAL"
    );

    account.credit(maximumBalance);

    Long accountId = accountRepository
            .saveAndFlush(account).getAccountId();

    String requestId = "INTEREST-" + accountId
            + "-" + YearMonth.from(month);

    try {

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> interestService.processMonthlyInterest(
                        accountId, month
                )
        );

        assertEquals(
                "Account balance limit exceeded",
                exception.getMessage()
        );

        Account foundAccount = accountRepository
                .findById(accountId).orElseThrow();

        assertEquals(0, maximumBalance
                .compareTo(foundAccount.getBalance()));

        assertTrue(bankingOperationRepository
                .findByRequestId(requestId).isEmpty());

        assertTrue(interestRecordRepository
                .findByAccount_AccountIdAndInterestMonth(
                        accountId, month
                ).isEmpty());

        assertTrue(transactionRepository
                .findByAccount_AccountIdOrderByTransactionIdDesc(
                        accountId
                ).isEmpty());

    } finally {

        interestRecordRepository.deleteAll(
                interestRecordRepository
                        .findByAccount_AccountIdOrderByInterestMonthDesc(
                                accountId
                        )
        );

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
void shouldPreventConcurrentDuplicateInterest()
        throws Exception {

    String accountNumber = "TEST" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 12);

    LocalDate month = YearMonth.now().atDay(1);

    Account account = new Account(
            accountNumber, "SAVINGS", "INDIVIDUAL"
    );

    account.credit(new BigDecimal("30000.00"));

    Long accountId = accountRepository
            .saveAndFlush(account).getAccountId();

    String requestId = "INTEREST-" + accountId
            + "-" + YearMonth.from(month);

    ExecutorService executor =
            Executors.newFixedThreadPool(2);

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    try {

        Future<Long> first = executor.submit(() -> {

            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start timed out");
            }

            return interestService
                    .processMonthlyInterest(accountId, month)
                    .getInterestRecordId();
        });

        Future<Long> second = executor.submit(() -> {

            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start timed out");
            }

            return interestService
                    .processMonthlyInterest(accountId, month)
                    .getInterestRecordId();
        });

        assertTrue(ready.await(10, TimeUnit.SECONDS));

        start.countDown();

        Long firstRecordId =
                first.get(20, TimeUnit.SECONDS);

        Long secondRecordId =
                second.get(20, TimeUnit.SECONDS);

        assertNotNull(firstRecordId);
        assertEquals(firstRecordId, secondRecordId);

        Account foundAccount = accountRepository
                .findById(accountId).orElseThrow();

        assertEquals(0, new BigDecimal("30100.00")
                .compareTo(foundAccount.getBalance()));

        assertEquals(1, interestRecordRepository
                .findByAccount_AccountIdOrderByInterestMonthDesc(
                        accountId
                ).size());

        BankingOperation operation =
                bankingOperationRepository
                        .findByRequestId(requestId)
                        .orElseThrow();

        assertEquals("SUCCESS", operation.getStatus());

        assertEquals(1, transactionRepository
                .findByOperation_OperationId(
                        operation.getOperationId()
                ).size());

    } finally {

        start.countDown();

        executor.shutdownNow();

        if (!executor.awaitTermination(
                30, TimeUnit.SECONDS)) {

            throw new IllegalStateException(
                    "Workers did not terminate; cleanup unsafe"
            );
        }

        interestRecordRepository.deleteAll(
                interestRecordRepository
                        .findByAccount_AccountIdOrderByInterestMonthDesc(
                                accountId
                        )
        );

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
}