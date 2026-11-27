
package com.banking.system.repository;

import com.banking.system.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository
        extends JpaRepository<Transaction, Long> {

    List<Transaction>
        findByAccount_AccountIdOrderByTransactionIdDesc(
                Long accountId
        );

    List<Transaction> findByOperation_OperationId(
            Long operationId
    );
}
