
package com.banking.system.repository;

import com.banking.system.entity.Account;
import com.banking.system.entity.InterestRecord;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class InterestRecordRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private InterestRecordRepository interestRecordRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndFindInterestRecords() {

        Account accountA = accountRepository.save(
                new Account(
                        "TESTINT1001",
                        "SAVINGS",
                        "INDIVIDUAL"
                )
        );

        Account accountB = accountRepository.save(
                new Account(
                        "TESTINT1002",
                        "SAVINGS",
                        "INDIVIDUAL"
                )
        );

        LocalDate october = LocalDate.of(2026, 10, 1);
        LocalDate november = LocalDate.of(2026, 11, 1);
        LocalDate december = LocalDate.of(2026, 12, 1);

        InterestRecord octoberRecord =
                interestRecordRepository.save(
                        new InterestRecord(
                                accountA,
                                october,
                                new BigDecimal("22500.00"),
                                new BigDecimal("4.00"),
                                new BigDecimal("75.00")
                        )
                );

        InterestRecord novemberRecord =
                interestRecordRepository.save(
                        new InterestRecord(
                                accountA,
                                november,
                                new BigDecimal("24000.00"),
                                new BigDecimal("4.00"),
                                new BigDecimal("80.00")
                        )
                );

        interestRecordRepository.save(
                new InterestRecord(
                        accountB,
                        november,
                        new BigDecimal("30000.00"),
                        new BigDecimal("4.00"),
                        new BigDecimal("100.00")
                )
        );

        assertNotNull(octoberRecord.getInterestRecordId());
        assertNotNull(novemberRecord.getInterestRecordId());

        entityManager.flush();
        entityManager.clear();

        assertTrue(
                interestRecordRepository
                        .existsByAccount_AccountIdAndInterestMonth(
                                accountA.getAccountId(),
                                november
                        )
        );

        assertFalse(
                interestRecordRepository
                        .existsByAccount_AccountIdAndInterestMonth(
                                accountA.getAccountId(),
                                december
                        )
        );

        List<InterestRecord> records =
                interestRecordRepository
                        .findByAccount_AccountIdOrderByInterestMonthDesc(
                                accountA.getAccountId()
                        );

        assertEquals(2, records.size());

        InterestRecord latestRecord = records.get(0);

        assertEquals(
                novemberRecord.getInterestRecordId(),
                latestRecord.getInterestRecordId()
        );

        assertEquals(november, latestRecord.getInterestMonth());

        assertEquals(
                octoberRecord.getInterestRecordId(),
                records.get(1).getInterestRecordId()
        );

        assertEquals(october, records.get(1).getInterestMonth());

        assertEquals(
                accountA.getAccountId(),
                latestRecord.getAccount().getAccountId()
        );

        assertEquals(0, new BigDecimal("24000.00")
                .compareTo(latestRecord.getEligibleBalance()));

        assertEquals(0, new BigDecimal("4.00")
                .compareTo(latestRecord.getAnnualRate()));

        assertEquals(0, new BigDecimal("80.00")
                .compareTo(latestRecord.getInterestAmount()));

        assertNotNull(latestRecord.getCreatedAt());
    }
}
