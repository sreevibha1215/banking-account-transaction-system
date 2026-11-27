
package com.banking.system.repository;

import com.banking.system.entity.BankingOperation;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BankingOperationRepositoryTest {

    @Autowired
    private BankingOperationRepository bankingOperationRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndFindOperationByRequestId() {

        BankingOperation operation = new BankingOperation(
                "TEST-REQ-1001",
                "DEPOSIT"
        );

        BankingOperation savedOperation =
                bankingOperationRepository.save(operation);

        assertNotNull(savedOperation.getOperationId());

        entityManager.flush();
        entityManager.clear();

        BankingOperation foundOperation =
                bankingOperationRepository
                        .findByRequestId("TEST-REQ-1001")
                        .orElseThrow();

        assertEquals(
                savedOperation.getOperationId(),
                foundOperation.getOperationId()
        );

        assertEquals("TEST-REQ-1001",
                foundOperation.getRequestId());

        assertEquals("DEPOSIT",
                foundOperation.getOperationType());

        assertEquals("PENDING",
                foundOperation.getStatus());

        assertNotNull(foundOperation.getCreatedAt());

        assertNull(foundOperation.getCompletedAt());
    }

    @Test
    void shouldReturnEmptyForUnknownRequestId() {

        assertTrue(
                bankingOperationRepository
                        .findByRequestId("NON-EXISTENT-REQUEST")
                        .isEmpty()
        );
    }
}
