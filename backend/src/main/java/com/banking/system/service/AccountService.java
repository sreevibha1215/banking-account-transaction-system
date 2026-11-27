
package com.banking.system.service;

import com.banking.system.entity.Account;
import com.banking.system.entity.AccountHolder;
import com.banking.system.entity.Customer;
import com.banking.system.exception.BusinessException;

import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.AccountHolderRepository;
import com.banking.system.repository.CustomerRepository;

import org.springframework.stereotype.Service;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    private final AccountHolderRepository accountHolderRepository;

    private final CustomerRepository customerRepository;

    public AccountService(
            AccountRepository accountRepository,
            AccountHolderRepository accountHolderRepository,
            CustomerRepository customerRepository
    ) {
        this.accountRepository = accountRepository;
        this.accountHolderRepository = accountHolderRepository;
        this.customerRepository = customerRepository;
    }

    private Customer getVerifiedCustomer(Long customerId) {

        if (customerId == null || customerId <= 0) {
            throw new BusinessException("Invalid customer ID");
        }

        Customer customer = customerRepository
                .findById(customerId)
                .orElseThrow(() ->
                        new BusinessException("Customer not found"));

        if (!"VERIFIED".equals(customer.getKycStatus())) {
            throw new BusinessException(
                    "Customer KYC is not verified"
            );
        }

        return customer;
    }

    private void validateAccountType(
            Customer customer,
            String accountType
    ) {

        boolean residentAccount =
                "SAVINGS".equals(accountType)
                || "CURRENT".equals(accountType);

        boolean nriAccount =
                "NRE".equals(accountType)
                || "NRO".equals(accountType);

        if (!residentAccount && !nriAccount) {
            throw new BusinessException("Invalid account type");
        }

        if ("RESIDENT".equals(customer.getCustomerType())
                && !residentAccount) {
            throw new BusinessException(
                    "Resident customers can open SAVINGS or CURRENT accounts only"
            );
        }

        if ("NRI".equals(customer.getCustomerType())
                && !nriAccount) {
            throw new BusinessException(
                    "NRI customers can open NRE or NRO accounts only"
            );
        }
    }

    
    private String generateAccountNumber() {

        String accountNumber;

        do {
            accountNumber = "ACC" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 12)
                    .toUpperCase();

        } while (accountRepository
                .existsByAccountNumber(accountNumber));

        return accountNumber;
    }

    @Transactional
    public Account createIndividualAccount(
            Long customerId,
            String accountType
    ) {

        Customer customer =
                getVerifiedCustomer(customerId);

        validateAccountType(customer, accountType);

        Account account = new Account(
                generateAccountNumber(),
                accountType,
                "INDIVIDUAL"
        );

        Account savedAccount =
                accountRepository.save(account);

        AccountHolder accountHolder = new AccountHolder(
                savedAccount,
                customer,
                "PRIMARY",
                false
        );

        accountHolderRepository.save(accountHolder);

        return savedAccount;
    }

    @Transactional
    public Account createJointAccount(
            Long primaryCustomerId,
            Long secondaryCustomerId,
            String accountType,
            boolean primaryConsent,
            boolean secondaryConsent
    ) {

        Customer primaryCustomer =
                getVerifiedCustomer(primaryCustomerId);

        Customer secondaryCustomer =
                getVerifiedCustomer(secondaryCustomerId);

        if (primaryCustomerId.equals(secondaryCustomerId)) {
            throw new BusinessException(
                    "Joint account requires two distinct customers"
            );
        }

        if (!"RESIDENT".equals(primaryCustomer.getCustomerType())
                || !"RESIDENT".equals(secondaryCustomer.getCustomerType())) {
            throw new BusinessException(
                    "Joint accounts require two resident customers"
            );
        }

        validateAccountType(primaryCustomer, accountType);

        if (!primaryConsent || !secondaryConsent) {
            throw new BusinessException(
                    "Both customers must provide consent"
            );
        }

        Account account = new Account(
                generateAccountNumber(),
                accountType,
                "JOINT"
        );

        Account savedAccount =
                accountRepository.save(account);

        AccountHolder primaryHolder = new AccountHolder(
                savedAccount,
                primaryCustomer,
                "PRIMARY",
                true
        );

        AccountHolder secondaryHolder = new AccountHolder(
                savedAccount,
                secondaryCustomer,
                "SECONDARY",
                true
        );

        accountHolderRepository.save(primaryHolder);
        accountHolderRepository.save(secondaryHolder);

        return savedAccount;
    }

}
