import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';

import {
  provideHttpClientTesting,
  HttpTestingController
} from '@angular/common/http/testing';

import { Dashboard } from './dashboard';

describe('Dashboard', () => {

  let component: Dashboard;
  let fixture: ComponentFixture<Dashboard>;
  let httpTesting: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Dashboard);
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

  it('should retrieve account balance', () => {

    component.accountId = 516;
    component.getBalance();

    const request = httpTesting.expectOne(
      'http://localhost:8080/api/accounts/516/balance'
    );

    expect(request.request.method).toBe('GET');

    request.flush({
      accountId: 516,
      balance: 30100
    });

    expect(component.balanceResponse()?.balance)
      .toBe(30100);

    expect(component.loading()).toBe(false);
  });

  it('should reject invalid account ID', () => {

    component.accountId = 0;
    component.getBalance();

    expect(component.errorMessage())
      .toBe('Please enter a valid account ID.');

    httpTesting.expectNone(
      'http://localhost:8080/api/accounts/0/balance'
    );
  });
  // TRANSACTION SUMMARY TESTS

it('should retrieve transaction summary successfully', () => {

  component.accountId = 786;

  component.getSummary();

  const req = httpTesting.expectOne(
    'http://localhost:8080/api/accounts/786/summary'
  );

  expect(req.request.method).toBe('GET');

  const response = {
    accountId: 786,
    transactionCount: 3,
    totalCredits: 20000,
    totalDebits: 5000.99,
    netAmount: 14999.01
  };

  req.flush(response);

  expect(component.summaryResponse()).toEqual(response);

  expect(component.summaryLoading()).toBe(false);
});

it('should reject invalid summary account ID', () => {

  component.accountId = 0;

  component.getSummary();

  expect(component.summaryError()).toBe(
    'Please enter a valid account ID.'
  );

  httpTesting.expectNone(
    'http://localhost:8080/api/accounts/0/summary'
  );
});

it('should handle summary backend errors', () => {

  component.accountId = 999999;

  component.getSummary();

  const req = httpTesting.expectOne(
    'http://localhost:8080/api/accounts/999999/summary'
  );

  req.flush(
    { message: 'Account not found' },
    { status: 400, statusText: 'Bad Request' }
  );

  expect(component.summaryError())
    .toBe('Account not found');

  expect(component.summaryResponse()).toBeNull();

  expect(component.summaryLoading()).toBe(false);
});

it('should prevent simultaneous summary requests', () => {

  component.accountId = 786;

  component.getSummary();

  const req = httpTesting.expectOne(
    'http://localhost:8080/api/accounts/786/summary'
  );

  expect(component.summaryLoading()).toBe(true);

  component.getSummary();

  httpTesting.expectNone(
    'http://localhost:8080/api/accounts/786/summary'
  );

  req.flush({
    accountId: 786,
    transactionCount: 3,
    totalCredits: 20000,
    totalDebits: 5000.99,
    netAmount: 14999.01
  });

  expect(component.summaryLoading()).toBe(false);
});
});