
package com.banking.system.repository;

import com.banking.system.entity.Account;
import com.banking.system.entity.BankingOperation;
import com.banking.system.entity.Transaction;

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
class TransactionRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankingOperationRepository bankingOperationRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndFindAccountTransactions() {

        Account accountA = accountRepository.save(
                new Account(
                        "TESTTXN1001",
                        "SAVINGS",
                        "INDIVIDUAL"
                )
        );

        Account accountB = accountRepository.save(
                new Account(
                        "TESTTXN1002",
                        "SAVINGS",
                        "INDIVIDUAL"
                )
        );

        BankingOperation deposit =
                bankingOperationRepository.save(
                        new BankingOperation(
                                "TEST-TXN-REQ-1001",
                                "DEPOSIT"
                        )
                );

        BankingOperation withdrawal =
                bankingOperationRepository.save(
                        new BankingOperation(
                                "TEST-TXN-REQ-1002",
                                "WITHDRAWAL"
                        )
                );

        BankingOperation anotherDeposit =
                bankingOperationRepository.save(
                        new BankingOperation(
                                "TEST-TXN-REQ-1003",
                                "DEPOSIT"
                        )
                );

        Transaction firstTransaction =
                transactionRepository.save(
                        new Transaction(
                                deposit,
                                accountA,
                                "CREDIT",
                                new BigDecimal("1000.00"),
                                new BigDecimal("1000.00")
                        )
                );

        Transaction secondTransaction =
                transactionRepository.save(
                        new Transaction(
                                withdrawal,
                                accountA,
                                "DEBIT",
                                new BigDecimal("200.00"),
                                new BigDecimal("800.00")
                        )
                );

        transactionRepository.save(
                new Transaction(
                        anotherDeposit,
                        accountB,
                        "CREDIT",
                        new BigDecimal("500.00"),
                        new BigDecimal("500.00")
                )
        );

        assertNotNull(firstTransaction.getTransactionId());
        assertNotNull(secondTransaction.getTransactionId());

        entityManager.flush();
        entityManager.clear();

        List<Transaction> transactions =
                transactionRepository
                        .findByAccount_AccountIdOrderByTransactionIdDesc(
                                accountA.getAccountId()
                        );

        assertEquals(2, transactions.size());

        Transaction latestTransaction = transactions.get(0);

        assertEquals(
                secondTransaction.getTransactionId(),
                latestTransaction.getTransactionId()
        );

        assertEquals(
                firstTransaction.getTransactionId(),
                transactions.get(1).getTransactionId()
        );

        assertEquals("DEBIT",
                latestTransaction.getTransactionType());

        assertEquals(0, new BigDecimal("200.00")
                .compareTo(latestTransaction.getAmount()));

        assertEquals(0, new BigDecimal("800.00")
                .compareTo(latestTransaction.getBalanceAfter()));

        assertEquals(
                accountA.getAccountId(),
                latestTransaction.getAccount().getAccountId()
        );

        assertEquals(
                withdrawal.getOperationId(),
                latestTransaction.getOperation().getOperationId()
        );

        assertNotNull(latestTransaction.getCreatedAt());
    }
}
