package com.banking.system.controller;

import com.banking.system.dto.InterestProcessRequest;
import com.banking.system.dto.InterestResponse;
import com.banking.system.entity.InterestRecord;
import com.banking.system.service.InterestService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interest")
public class InterestController {

    private final InterestService interestService;

    public InterestController(InterestService interestService) {
        this.interestService = interestService;
    }

    @PostMapping("/process")
    public ResponseEntity<InterestResponse> processInterest(
            @Valid @RequestBody InterestProcessRequest request) {

        InterestRecord record = interestService.processMonthlyInterest(
            request.accountId(),
            request.interestMonth()
        );

        return ResponseEntity.ok(InterestResponse.from(record));
    }
}
