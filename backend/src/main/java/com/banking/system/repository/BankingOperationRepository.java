
package com.banking.system.repository;

import com.banking.system.entity.BankingOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankingOperationRepository
        extends JpaRepository<BankingOperation, Long> {

    Optional<BankingOperation> findByRequestId(String requestId);
}
