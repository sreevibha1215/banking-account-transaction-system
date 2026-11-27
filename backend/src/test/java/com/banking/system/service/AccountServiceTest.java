
package com.banking.system.service;

import com.banking.system.entity.Account;
import com.banking.system.entity.AccountHolder;
import com.banking.system.entity.Customer;
import com.banking.system.exception.BusinessException;
import com.banking.system.repository.AccountRepository;
import com.banking.system.repository.AccountHolderRepository;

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
class AccountServiceTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountHolderRepository accountHolderRepository;

    @Autowired
    private EntityManager entityManager;

    private Customer createVerifiedCustomer(
            String email,
            String customerType
    ) {

        Customer customer = customerService.registerCustomer(
                "Test Customer",
                email,
                "9876543210",
                customerType
        );

        return customerService.updateKycStatus(
                customer.getCustomerId(),
                "VERIFIED"
        );
    }

    @Test
    void shouldCreateIndividualSavingsAccount() {

        Customer customer = createVerifiedCustomer(
                "individual.test@example.com",
                "RESIDENT"
        );

        Account account = accountService.createIndividualAccount(
                customer.getCustomerId(),
                "SAVINGS"
        );

        assertNotNull(account.getAccountId());

        entityManager.flush();
        entityManager.clear();

        Account found = accountRepository
                .findById(account.getAccountId())
                .orElseThrow();

        assertEquals("SAVINGS", found.getAccountType());
        assertEquals("INDIVIDUAL", found.getOwnershipType());
        assertEquals("ACTIVE", found.getStatus());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(found.getBalance())
        );

        assertTrue(
                found.getAccountNumber().matches("ACC[0-9A-F]{12}")
        );

        List<AccountHolder> holders = accountHolderRepository
                .findByAccount_AccountId(found.getAccountId());

        assertEquals(1, holders.size());
        assertEquals("PRIMARY", holders.get(0).getHolderRole());

        assertEquals(
                customer.getCustomerId(),
                holders.get(0).getCustomer().getCustomerId()
        );

        assertFalse(holders.get(0).getConsentGiven());
    }

    @Test
    void shouldCreateNriAccount() {

        Customer customer = createVerifiedCustomer(
                "nri.account@example.com",
                "NRI"
        );

        Account account = accountService.createIndividualAccount(
                customer.getCustomerId(),
                "NRE"
        );

        entityManager.flush();
        entityManager.clear();

        Account found = accountRepository
                .findById(account.getAccountId())
                .orElseThrow();

        assertEquals("NRE", found.getAccountType());
        assertEquals("INDIVIDUAL", found.getOwnershipType());
    }

    @Test
    void shouldRejectUnverifiedCustomer() {

        Customer customer = customerService.registerCustomer(
                "Pending Customer",
                "pending.account@example.com",
                "9876543210",
                "RESIDENT"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> accountService.createIndividualAccount(
                        customer.getCustomerId(),
                        "SAVINGS"
                )
        );

        assertEquals(
                "Customer KYC is not verified",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectInvalidAccountEligibility() {

        Customer customer = createVerifiedCustomer(
                "eligibility.test@example.com",
                "RESIDENT"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> accountService.createIndividualAccount(
                        customer.getCustomerId(),
                        "NRE"
                )
        );

        assertEquals(
                "Resident customers can open SAVINGS or CURRENT accounts only",
                exception.getMessage()
        );
    }

    @Test
    void shouldCreateJointAccount() {

        Customer primary = createVerifiedCustomer(
                "joint.primary@example.com",
                "RESIDENT"
        );

        Customer secondary = createVerifiedCustomer(
                "joint.secondary@example.com",
                "RESIDENT"
        );

        Account account = accountService.createJointAccount(
                primary.getCustomerId(),
                secondary.getCustomerId(),
                "SAVINGS",
                true,
                true
        );

        entityManager.flush();
        entityManager.clear();

        Account found = accountRepository
                .findById(account.getAccountId())
                .orElseThrow();

        assertEquals("JOINT", found.getOwnershipType());
        assertEquals("SAVINGS", found.getAccountType());
        assertEquals("ACTIVE", found.getStatus());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(found.getBalance())
        );

        List<AccountHolder> holders = accountHolderRepository
                .findByAccount_AccountId(found.getAccountId());

        assertEquals(2, holders.size());

        AccountHolder primaryHolder = holders.stream()
                .filter(holder ->
                        "PRIMARY".equals(holder.getHolderRole()))
                .findFirst()
                .orElseThrow();

        AccountHolder secondaryHolder = holders.stream()
                .filter(holder ->
                        "SECONDARY".equals(holder.getHolderRole()))
                .findFirst()
                .orElseThrow();

        assertEquals(
                primary.getCustomerId(),
                primaryHolder.getCustomer().getCustomerId()
        );

        assertEquals(
                secondary.getCustomerId(),
                secondaryHolder.getCustomer().getCustomerId()
        );

        assertTrue(primaryHolder.getConsentGiven());
        assertTrue(secondaryHolder.getConsentGiven());
    }

    @Test
    void shouldRejectSameCustomerForJointAccount() {

        Customer customer = createVerifiedCustomer(
                "same.holder@example.com",
                "RESIDENT"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> accountService.createJointAccount(
                        customer.getCustomerId(),
                        customer.getCustomerId(),
                        "SAVINGS",
                        true,
                        true
                )
        );

        assertEquals(
                "Joint account requires two distinct customers",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectJointAccountWithoutConsent() {

        Customer primary = createVerifiedCustomer(
                "consent.primary@example.com",
                "RESIDENT"
        );

        Customer secondary = createVerifiedCustomer(
                "consent.secondary@example.com",
                "RESIDENT"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> accountService.createJointAccount(
                        primary.getCustomerId(),
                        secondary.getCustomerId(),
                        "SAVINGS",
                        true,
                        false
                )
        );

        assertEquals(
                "Both customers must provide consent",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNriJointAccount() {

        Customer primary = createVerifiedCustomer(
                "resident.joint@example.com",
                "RESIDENT"
        );

        Customer secondary = createVerifiedCustomer(
                "nri.joint@example.com",
                "NRI"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> accountService.createJointAccount(
                        primary.getCustomerId(),
                        secondary.getCustomerId(),
                        "SAVINGS",
                        true,
                        true
                )
        );

        assertEquals(
                "Joint accounts require two resident customers",
                exception.getMessage()
        );
    }

}
