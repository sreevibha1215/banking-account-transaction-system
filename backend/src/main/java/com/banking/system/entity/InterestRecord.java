
package com.banking.system.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "interest_records",
    uniqueConstraints = @UniqueConstraint(
        name = "interest_records_account_month_unique",
        columnNames = {"account_id", "interest_month"}
    )
)
public class InterestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "interest_record_id")
    private Long interestRecordId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "interest_month", nullable = false)
    private LocalDate interestMonth;

    @Column(name = "eligible_balance", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal eligibleBalance;

    @Column(name = "annual_rate", nullable = false,
            precision = 5, scale = 2)
    private BigDecimal annualRate;

    @Column(name = "interest_amount", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal interestAmount;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected InterestRecord() {
    }

public InterestRecord(
        Account account,
        LocalDate interestMonth,
        BigDecimal eligibleBalance,
        BigDecimal annualRate,
        BigDecimal interestAmount
) {
    this.account = account;
    this.interestMonth = interestMonth;
    this.eligibleBalance = eligibleBalance;
    this.annualRate = annualRate;
    this.interestAmount = interestAmount;
}

public Long getInterestRecordId() {
    return interestRecordId;
}

public Account getAccount() {
    return account;
}

public LocalDate getInterestMonth() {
    return interestMonth;
}

public BigDecimal getEligibleBalance() {
    return eligibleBalance;
}

public BigDecimal getAnnualRate() {
    return annualRate;
}

public BigDecimal getInterestAmount() {
    return interestAmount;
}

public OffsetDateTime getCreatedAt() {
    return createdAt;
}

}
