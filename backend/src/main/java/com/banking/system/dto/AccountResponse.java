package com.banking.system.dto;

import com.banking.system.entity.Account;
import java.math.BigDecimal;

public record AccountResponse(

        Long accountId,
        String accountNumber,
        String accountType,
        String ownershipType,
        BigDecimal balance,
        String status

) {

    public static AccountResponse from(Account account) {

        return new AccountResponse(
                account.getAccountId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getOwnershipType(),
                account.getBalance(),
                account.getStatus()
        );
    }
}