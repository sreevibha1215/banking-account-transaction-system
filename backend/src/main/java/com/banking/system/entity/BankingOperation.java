
package com.banking.system.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "banking_operations")
public class BankingOperation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "operation_id")
    private Long operationId;

    @Column(name = "request_id", nullable = false,
            unique = true, length = 100)
    private String requestId;

    @Column(name = "operation_type", nullable = false, length = 20)
    private String operationType;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    protected BankingOperation() {
    }

public BankingOperation(
        String requestId,
        String operationType
) {
    this.requestId = requestId;
    this.operationType = operationType;
}

public Long getOperationId() {
    return operationId;
}

public String getRequestId() {
    return requestId;
}

public String getOperationType() {
    return operationType;
}

public String getStatus() {
    return status;
}

public OffsetDateTime getCreatedAt() {
    return createdAt;
}

public OffsetDateTime getCompletedAt() {
    return completedAt;
}

}
