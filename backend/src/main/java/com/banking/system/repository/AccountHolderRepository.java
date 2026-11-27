
package com.banking.system.repository;

import com.banking.system.entity.AccountHolder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountHolderRepository
        extends JpaRepository<AccountHolder, Long> {

    List<AccountHolder> findByAccount_AccountId(Long accountId);
}
