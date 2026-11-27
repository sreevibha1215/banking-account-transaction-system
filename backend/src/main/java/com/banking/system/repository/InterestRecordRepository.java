
package com.banking.system.repository;

import com.banking.system.entity.InterestRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface InterestRecordRepository
        extends JpaRepository<InterestRecord, Long> {

    boolean existsByAccount_AccountIdAndInterestMonth(
            Long accountId,
            LocalDate interestMonth
    );

    List<InterestRecord>
        findByAccount_AccountIdOrderByInterestMonthDesc(
                Long accountId
        );
}
