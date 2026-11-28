package com.banking.system.dto;

import com.banking.system.entity.InterestRecord;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InterestResponse(

    Long interestRecordId,
    Long accountId,
    LocalDate interestMonth,
    BigDecimal eligibleBalance,
    BigDecimal annualRate,
    BigDecimal interestAmount

) {

    public static InterestResponse from(InterestRecord record) {

        return new InterestResponse(
            record.getInterestRecordId(),
            record.getAccount().getAccountId(),
            record.getInterestMonth(),
            record.getEligibleBalance(),
            record.getAnnualRate(),
            record.getInterestAmount()
        );
    }
}