import { ComponentFixture, TestBed } from '@angular/core/testing';

import { provideHttpClient } from '@angular/common/http';

import {
  provideHttpClientTesting,
  HttpTestingController
} from '@angular/common/http/testing';

import { Transactions } from './transactions';

describe('Transactions', () => {

  let component: Transactions;
  let fixture: ComponentFixture<Transactions>;
  let httpTesting: HttpTestingController;

  const baseUrl =
    'http://localhost:8080/api/transactions';

  const depositResponse = {
    transactionId: 664,
    operationId: 745,
    accountId: 786,
    transactionType: 'CREDIT',
    amount: 20000,
    balanceAfter: 20000
  };

  const withdrawalResponse = {
    transactionId: 665,
    operationId: 746,
    accountId: 786,
    transactionType: 'DEBIT',
    amount: 1000.99,
    balanceAfter: 18999.01
  };

  const transferResponse = [
    {
      transactionId: 666,
      operationId: 750,
      accountId: 786,
      transactionType: 'DEBIT',
      amount: 4000,
      balanceAfter: 14999.01
    },
    {
      transactionId: 667,
      operationId: 750,
      accountId: 787,
      transactionType: 'CREDIT',
      amount: 4000,
      balanceAfter: 4000
    }
  ];

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [Transactions],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Transactions);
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

  // DEPOSIT TESTS

  it('should reject invalid deposit details', () => {

    component.depositForm.setValue({
      accountId: 786,
      amount: 0
    });

    component.deposit();

    expect(component.depositError())
      .toBe('Please enter valid deposit details.');

    httpTesting.expectNone(`${baseUrl}/deposit`);
  });

  it('should deposit money successfully', () => {

    component.depositForm.setValue({
      accountId: 786,
      amount: 20000
    });

    component.deposit();

    const req = httpTesting.expectOne(
      `${baseUrl}/deposit`
    );

    expect(req.request.method).toBe('POST');

    expect(req.request.body.accountId).toBe(786);
    expect(req.request.body.amount).toBe(20000);

    expect(req.request.body.requestId)
      .toMatch(/^DEP-/);

    req.flush(depositResponse);

    expect(component.depositResult())
      .toEqual(depositResponse);

    expect(component.depositing()).toBe(false);
    expect(component.activeOperation()).toBeNull();
  });

  it('should handle deposit backend errors', () => {

    component.depositForm.setValue({
      accountId: 999999,
      amount: 100
    });

    component.deposit();

    const req = httpTesting.expectOne(
      `${baseUrl}/deposit`
    );

    req.flush(
      { message: 'Account not found' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.depositError())
      .toBe('Account not found');

    expect(component.depositing()).toBe(false);
    expect(component.activeOperation()).toBeNull();
  });
// WITHDRAWAL TESTS

it('should reject invalid withdrawal details', () => {

  component.withdrawalForm.setValue({
    accountId: 786,
    amount: -100
  });

  component.withdraw();

  expect(component.withdrawalError())
    .toBe('Please enter valid withdrawal details.');

  httpTesting.expectNone(`${baseUrl}/withdraw`);
});

it('should withdraw money successfully', () => {

  component.withdrawalForm.setValue({
    accountId: 786,
    amount: 1000.99
  });

  component.withdraw();

  const req = httpTesting.expectOne(
    `${baseUrl}/withdraw`
  );

  expect(req.request.method).toBe('POST');
  expect(req.request.body.accountId).toBe(786);
  expect(req.request.body.amount).toBe(1000.99);

  expect(req.request.body.requestId)
    .toMatch(/^WDR-/);

  req.flush(withdrawalResponse);

  expect(component.withdrawalResult())
    .toEqual(withdrawalResponse);

  expect(component.withdrawing()).toBe(false);
  expect(component.activeOperation()).toBeNull();
});

it('should handle insufficient withdrawal balance', () => {

  component.withdrawalForm.setValue({
    accountId: 786,
    amount: 25000
  });

  component.withdraw();

  const req = httpTesting.expectOne(
    `${baseUrl}/withdraw`
  );

  req.flush(
    { message: 'Insufficient balance' },
    { status: 400, statusText: 'Bad Request' }
  );

  expect(component.withdrawalError())
    .toBe('Insufficient balance');

  expect(component.withdrawing()).toBe(false);
  expect(component.activeOperation()).toBeNull();
});
// FUND TRANSFER TESTS

it('should reject invalid transfer details', () => {

  component.transferForm.setValue({
    senderAccountId: 786,
    receiverAccountId: 787,
    amount: 0
  });

  component.transfer();

  expect(component.transferError())
    .toBe('Please enter valid transfer details.');

  httpTesting.expectNone(`${baseUrl}/transfer`);
});

it('should reject same account transfer', () => {

  component.transferForm.setValue({
    senderAccountId: 786,
    receiverAccountId: 786,
    amount: 4000
  });

  component.transfer();

  expect(component.transferError())
    .toBe('Cannot transfer to the same account.');

  httpTesting.expectNone(`${baseUrl}/transfer`);
});

it('should transfer money successfully', () => {

  component.transferForm.setValue({
    senderAccountId: 786,
    receiverAccountId: 787,
    amount: 4000
  });

  component.transfer();

  const req = httpTesting.expectOne(
    `${baseUrl}/transfer`
  );

  expect(req.request.method).toBe('POST');

  expect(req.request.body.senderAccountId).toBe(786);
  expect(req.request.body.receiverAccountId).toBe(787);
  expect(req.request.body.amount).toBe(4000);

  expect(req.request.body.requestId)
    .toMatch(/^TRF-/);

  req.flush(transferResponse);

  expect(component.transferResult())
    .toEqual(transferResponse);

  expect(component.transferResult().length).toBe(2);

  expect(component.transferring()).toBe(false);
  expect(component.activeOperation()).toBeNull();
});

it('should handle insufficient transfer balance', () => {

  component.transferForm.setValue({
    senderAccountId: 786,
    receiverAccountId: 787,
    amount: 25000
  });

  component.transfer();

  const req = httpTesting.expectOne(
    `${baseUrl}/transfer`
  );

  req.flush(
    { message: 'Insufficient balance' },
    { status: 400, statusText: 'Bad Request' }
  );

  expect(component.transferError())
    .toBe('Insufficient balance');

  expect(component.transferring()).toBe(false);
  expect(component.activeOperation()).toBeNull();
});
it('should reuse request ID when retrying a deposit', () => {

  component.depositForm.setValue({
    accountId: 786,
    amount: 20000
  });

  component.deposit();

  const firstRequest = httpTesting.expectOne(
    `${baseUrl}/deposit`
  );

  const originalRequestId =
    firstRequest.request.body.requestId;

  firstRequest.error(new ProgressEvent('error'));

  expect(component.depositing()).toBe(false);
  expect(component.activeOperation()).toBe('DEPOSIT');

  expect(component.depositError()).toBe(
    'Deposit result uncertain. Retry with the same details.'
  );

  component.deposit();

  const retryRequest = httpTesting.expectOne(
    `${baseUrl}/deposit`
  );

  expect(retryRequest.request.body.requestId)
    .toBe(originalRequestId);

  expect(retryRequest.request.body)
    .toEqual(firstRequest.request.body);

  retryRequest.flush(depositResponse);

  expect(component.depositResult())
    .toEqual(depositResponse);

  expect(component.activeOperation()).toBeNull();
});
it('should reuse request ID when retrying a withdrawal', () => {

  component.withdrawalForm.setValue({
    accountId: 786,
    amount: 1000.99
  });

  component.withdraw();

  const firstRequest = httpTesting.expectOne(
    `${baseUrl}/withdraw`
  );

  const originalRequestId =
    firstRequest.request.body.requestId;

  firstRequest.error(new ProgressEvent('error'));

  expect(component.withdrawing()).toBe(false);

  expect(component.activeOperation())
    .toBe('WITHDRAWAL');

  component.withdraw();

  const retryRequest = httpTesting.expectOne(
    `${baseUrl}/withdraw`
  );

  expect(retryRequest.request.body.requestId)
    .toBe(originalRequestId);

  expect(retryRequest.request.body)
    .toEqual(firstRequest.request.body);

  retryRequest.flush(withdrawalResponse);

  expect(component.withdrawalResult())
    .toEqual(withdrawalResponse);

  expect(component.activeOperation()).toBeNull();
});
it('should reuse request ID when retrying a transfer', () => {

  component.transferForm.setValue({
    senderAccountId: 786,
    receiverAccountId: 787,
    amount: 4000
  });

  component.transfer();

  const firstRequest = httpTesting.expectOne(
    `${baseUrl}/transfer`
  );

  const originalRequestId =
    firstRequest.request.body.requestId;

  firstRequest.error(new ProgressEvent('error'));

  expect(component.transferring()).toBe(false);

  expect(component.activeOperation())
    .toBe('TRANSFER');

  component.transfer();

  const retryRequest = httpTesting.expectOne(
    `${baseUrl}/transfer`
  );

  expect(retryRequest.request.body.requestId)
    .toBe(originalRequestId);

  expect(retryRequest.request.body)
    .toEqual(firstRequest.request.body);

  retryRequest.flush(transferResponse);

  expect(component.transferResult())
    .toEqual(transferResponse);

  expect(component.activeOperation()).toBeNull();
});
it('should reject modified details during deposit retry', () => {

  component.depositForm.setValue({
    accountId: 786,
    amount: 20000
  });

  component.deposit();

  const firstRequest = httpTesting.expectOne(
    `${baseUrl}/deposit`
  );

  firstRequest.error(new ProgressEvent('error'));

  component.depositForm.controls.amount.setValue(25000);

  component.deposit();

  expect(component.depositError()).toBe(
    'Retry the previous deposit with its original details first.'
  );

  httpTesting.expectNone(`${baseUrl}/deposit`);

  expect(component.activeOperation()).toBe('DEPOSIT');

  // Restore the original amount and resolve the request.

  component.depositForm.controls.amount.setValue(20000);

  component.deposit();

  const retryRequest = httpTesting.expectOne(
    `${baseUrl}/deposit`
  );

  expect(retryRequest.request.body)
    .toEqual(firstRequest.request.body);

  retryRequest.flush(depositResponse);

  expect(component.activeOperation()).toBeNull();
});
it('should block other operations until deposit is resolved', () => {

  component.depositForm.setValue({
    accountId: 999999,
    amount: 100
  });

  component.withdrawalForm.setValue({
    accountId: 786,
    amount: 100
  });

  component.transferForm.setValue({
    senderAccountId: 786,
    receiverAccountId: 787,
    amount: 100
  });

  component.deposit();

  const firstRequest = httpTesting.expectOne(
    `${baseUrl}/deposit`
  );

  expect(component.depositBlocked()).toBe(true);
  expect(component.withdrawalBlocked()).toBe(true);
  expect(component.transferBlocked()).toBe(true);

  // Attempt duplicate and concurrent submissions.

  component.deposit();
  component.withdraw();
  component.transfer();

  httpTesting.expectNone(`${baseUrl}/deposit`);
  httpTesting.expectNone(`${baseUrl}/withdraw`);
  httpTesting.expectNone(`${baseUrl}/transfer`);

  // Simulate network failure.

  firstRequest.error(new ProgressEvent('error'));

  expect(component.depositBlocked()).toBe(false);
  expect(component.withdrawalBlocked()).toBe(true);
  expect(component.transferBlocked()).toBe(true);

  component.withdraw();
  component.transfer();

  httpTesting.expectNone(`${baseUrl}/withdraw`);
  httpTesting.expectNone(`${baseUrl}/transfer`);

  // Retry the original deposit.

  component.deposit();

  const retryRequest = httpTesting.expectOne(
    `${baseUrl}/deposit`
  );

  expect(retryRequest.request.body)
    .toEqual(firstRequest.request.body);

  retryRequest.flush(
    { message: 'Account not found' },
    { status: 400, statusText: 'Bad Request' }
  );

  expect(component.depositError())
    .toBe('Account not found');

  expect(component.activeOperation()).toBeNull();

  expect(component.depositBlocked()).toBe(false);
  expect(component.withdrawalBlocked()).toBe(false);
  expect(component.transferBlocked()).toBe(false);
});
});