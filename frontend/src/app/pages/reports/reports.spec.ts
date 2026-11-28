import { ComponentFixture, TestBed } from '@angular/core/testing';

import { provideHttpClient } from '@angular/common/http';

import {
  provideHttpClientTesting,
  HttpTestingController
} from '@angular/common/http/testing';

import { Reports } from './reports';

describe('Reports', () => {

  let component: Reports;
  let fixture: ComponentFixture<Reports>;
  let httpTesting: HttpTestingController;

  const baseUrl =
    'http://localhost:8080/api/accounts';

  const transactionResponse = [
    {
      transactionId: 666,
      operationId: 750,
      accountId: 786,
      transactionType: 'DEBIT',
      amount: 4000,
      balanceAfter: 14999.01
    },
    {
      transactionId: 665,
      operationId: 746,
      accountId: 786,
      transactionType: 'DEBIT',
      amount: 1000.99,
      balanceAfter: 18999.01
    },
    {
      transactionId: 664,
      operationId: 745,
      accountId: 786,
      transactionType: 'CREDIT',
      amount: 20000,
      balanceAfter: 20000
    }
  ];

  const interestResponse = [
    {
      interestRecordId: 116,
      accountId: 787,
      interestMonth: '2026-11-01',
      eligibleBalance: 4000,
      annualRate: 4,
      interestAmount: 13.33
    }
  ];

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [Reports],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Reports);

    component = fixture.componentInstance;

    httpTesting = TestBed.inject(HttpTestingController);

    fixture.detectChanges();
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  // TEST 2: INVALID ACCOUNT ID

  it('should reject invalid account ID', () => {

    component.accountId = 0;

    component.getTransactionHistory();

    expect(component.errorMessage()).toBe(
      'Please enter a valid account ID.'
    );

    httpTesting.expectNone(
      `${baseUrl}/0/transactions`
    );
  });

  // TEST 3: TRANSACTION HISTORY

  it('should retrieve transaction history successfully', () => {

    component.accountId = 786;

    component.getTransactionHistory();

    const req = httpTesting.expectOne(
      `${baseUrl}/786/transactions`
    );

    expect(req.request.method).toBe('GET');

    req.flush(transactionResponse);

    expect(component.transactions())
      .toEqual(transactionResponse);

    expect(component.transactions()?.length).toBe(3);

    expect(component.reportAccountId()).toBe(786);

    expect(component.loading()).toBe(false);
  });

  // TEST 4: TRANSACTION HISTORY ERROR

  it('should handle transaction history backend errors', () => {

    component.accountId = 999999;

    component.getTransactionHistory();

    const req = httpTesting.expectOne(
      `${baseUrl}/999999/transactions`
    );

    req.flush(
      { message: 'Account not found' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.errorMessage())
      .toBe('Account not found');

    expect(component.transactions()).toBeNull();

    expect(component.loading()).toBe(false);
  });

  // TEST 5: INTEREST HISTORY

  it('should retrieve interest history successfully', () => {

    component.accountId = 787;

    component.getInterestHistory();

    const req = httpTesting.expectOne(
      `${baseUrl}/787/interest`
    );

    expect(req.request.method).toBe('GET');

    req.flush(interestResponse);

    expect(component.interestRecords())
      .toEqual(interestResponse);

    expect(component.reportAccountId()).toBe(787);

    expect(component.loading()).toBe(false);
  });

  // TEST 6: EMPTY INTEREST HISTORY

  it('should handle empty interest history', () => {

    component.accountId = 786;

    component.getInterestHistory();

    const req = httpTesting.expectOne(
      `${baseUrl}/786/interest`
    );

    req.flush([]);

    expect(component.interestRecords()).toEqual([]);

    expect(component.errorMessage()).toBe('');

    expect(component.reportAccountId()).toBe(786);

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain(
        'No interest records found for this account.'
      );
  });

  // TEST 7: INTEREST HISTORY ERROR

  it('should handle interest history backend errors', () => {

    component.accountId = 999999;

    component.getInterestHistory();

    const req = httpTesting.expectOne(
      `${baseUrl}/999999/interest`
    );

    req.flush(
      { message: 'Account not found' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.errorMessage())
      .toBe('Account not found');

    expect(component.interestRecords()).toBeNull();

    expect(component.loading()).toBe(false);
  });

  // TEST 8: CLEAR PREVIOUS REPORT

  it('should clear previous report when switching reports', () => {

    component.accountId = 786;

    component.getTransactionHistory();

    const transactionRequest = httpTesting.expectOne(
      `${baseUrl}/786/transactions`
    );

    transactionRequest.flush(transactionResponse);

    expect(component.transactions()?.length).toBe(3);

    component.accountId = 787;

    component.getInterestHistory();

    expect(component.transactions()).toBeNull();

    expect(component.reportAccountId()).toBeNull();

    const interestRequest = httpTesting.expectOne(
      `${baseUrl}/787/interest`
    );

    interestRequest.flush(interestResponse);

    expect(component.interestRecords())
      .toEqual(interestResponse);

    expect(component.reportAccountId()).toBe(787);
  });

  // TEST 9: SIMULTANEOUS REQUEST PREVENTION

  it('should prevent simultaneous report requests', () => {

    component.accountId = 786;

    component.getTransactionHistory();

    const req = httpTesting.expectOne(
      `${baseUrl}/786/transactions`
    );

    expect(component.loading()).toBe(true);

    component.getTransactionHistory();

    component.getInterestHistory();

    httpTesting.expectNone(
      `${baseUrl}/786/transactions`
    );

    httpTesting.expectNone(
      `${baseUrl}/786/interest`
    );

    req.flush(transactionResponse);

    expect(component.loading()).toBe(false);
  });

});