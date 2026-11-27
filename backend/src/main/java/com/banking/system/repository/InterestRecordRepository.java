package com.banking.system.repository;

import com.banking.system.entity.InterestRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InterestRecordRepository
        extends JpaRepository<InterestRecord, Long> {

    boolean existsByAccount_AccountIdAndInterestMonth(
            Long accountId,
            LocalDate interestMonth
    );

    List<InterestRecord> findByAccount_AccountIdOrderByInterestMonthDesc(
            Long accountId
    );

    Optional<InterestRecord> findByAccount_AccountIdAndInterestMonth(
            Long accountId,
            LocalDate interestMonth
    );
}