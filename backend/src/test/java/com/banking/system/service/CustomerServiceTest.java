
package com.banking.system.service;

import com.banking.system.entity.Customer;
import com.banking.system.exception.BusinessException;
import com.banking.system.repository.CustomerRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CustomerServiceTest {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldRegisterCustomer() {

        Customer customer = customerService.registerCustomer(
                "Test Customer",
                "service.test@example.com",
                "9876543210",
                "RESIDENT"
        );

        assertNotNull(customer.getCustomerId());

        entityManager.flush();
        entityManager.clear();

        Customer found = customerRepository
                .findById(customer.getCustomerId())
                .orElseThrow();

        assertEquals("Test Customer", found.getFullName());
        assertEquals("PENDING", found.getKycStatus());
        assertEquals("RESIDENT", found.getCustomerType());
    }

    @Test
    void shouldRejectDuplicateEmail() {

        customerService.registerCustomer(
                "First Customer",
                "duplicate.test@example.com",
                "9876543210",
                "RESIDENT"
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> customerService.registerCustomer(
                        "Second Customer",
                        "duplicate.test@example.com",
                        "9876543211",
                        "RESIDENT"
                )
        );

        assertEquals(
                "Email is already registered",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectInvalidCustomerType() {

        assertThrows(
                BusinessException.class,
                () -> customerService.registerCustomer(
                        "Test Customer",
                        "invalid.type@example.com",
                        "9876543210",
                        "INVALID"
                )
        );
    }

    @Test
    void shouldUpdateKycStatus() {

        Customer customer = customerService.registerCustomer(
                "KYC Test Customer",
                "kyc.test@example.com",
                "9876543210",
                "NRI"
        );

        Long customerId = customer.getCustomerId();

        customerService.updateKycStatus(
                customerId,
                "VERIFIED"
        );

        entityManager.flush();
        entityManager.clear();

        Customer found = customerRepository
                .findById(customerId)
                .orElseThrow();

        assertEquals("VERIFIED", found.getKycStatus());
    }

    @Test
    void shouldRejectInvalidKycStatus() {

        assertThrows(
                BusinessException.class,
                () -> customerService.updateKycStatus(
                        1L,
                        "INVALID"
                )
        );
    }

    @Test
    void shouldRejectUnknownCustomer() {

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> customerService.updateKycStatus(
                        Long.MAX_VALUE,
                        "VERIFIED"
                )
        );

        assertEquals(
                "Customer not found",
                exception.getMessage()
        );
    }
}
