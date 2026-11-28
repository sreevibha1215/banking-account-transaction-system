import { ComponentFixture, TestBed } from '@angular/core/testing';

import { provideHttpClient } from '@angular/common/http';

import {
  provideHttpClientTesting,
  HttpTestingController
} from '@angular/common/http/testing';

import { Interest } from './interest';

describe('Interest', () => {

  let component: Interest;
  let fixture: ComponentFixture<Interest>;
  let httpTesting: HttpTestingController;

  const baseUrl =
    'http://localhost:8080/api/interest/process';

  const interestResponse = {
    interestRecordId: 116,
    accountId: 787,
    interestMonth: '2026-11-01',
    eligibleBalance: 4000,
    annualRate: 4,
    interestAmount: 13.33
  };

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [Interest],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Interest);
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

  // INVALID ACCOUNT ID

  it('should reject invalid account ID', () => {

    component.interestForm.setValue({
      accountId: 0,
      month: '2026-11'
    });

    component.processInterest();

    expect(component.interestError()).toBe(
      'Please enter valid interest processing details.'
    );

    httpTesting.expectNone(baseUrl);
  });

  // MISSING MONTH

  it('should reject missing interest month', () => {

    component.interestForm.setValue({
      accountId: 787,
      month: ''
    });

    component.processInterest();

    expect(component.interestError()).toBe(
      'Please enter valid interest processing details.'
    );

    httpTesting.expectNone(baseUrl);
  });

  // FUTURE MONTH

  it('should reject future interest month', () => {

    const [year, month] =
      component.currentMonth.split('-').map(Number);

    const nextMonth = new Date(year, month, 1);

    const futureMonth =
      `${nextMonth.getFullYear()}-${String(
        nextMonth.getMonth() + 1
      ).padStart(2, '0')}`;

    component.interestForm.setValue({
      accountId: 787,
      month: futureMonth
    });

    component.processInterest();

    expect(component.interestError()).toBe(
      'Cannot process interest for a future month.'
    );

    httpTesting.expectNone(baseUrl);
  });

  // SUCCESSFUL PROCESSING

  it('should process interest successfully', () => {

    component.interestForm.setValue({
      accountId: 787,
      month: '2026-11'
    });

    component.processInterest();

    const req = httpTesting.expectOne(baseUrl);

    expect(req.request.method).toBe('POST');

    expect(req.request.body).toEqual({
      accountId: 787,
      interestMonth: '2026-11-01'
    });

    req.flush(interestResponse);

    expect(component.interestResult())
      .toEqual(interestResponse);

    expect(component.processing()).toBe(false);
  });

  // BACKEND ERROR

  it('should display account not found error', () => {

    component.interestForm.setValue({
      accountId: 999999,
      month: '2026-11'
    });

    component.processInterest();

    const req = httpTesting.expectOne(baseUrl);

    req.flush(
      { message: 'Account not found' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.interestError())
      .toBe('Account not found');

    expect(component.interestResult()).toBeNull();

    expect(component.processing()).toBe(false);
  });

  // DUPLICATE PROCESSING

  it('should send identical details for repeated processing', () => {

    component.interestForm.setValue({
      accountId: 787,
      month: '2026-11'
    });

    component.processInterest();

    const firstRequest =
      httpTesting.expectOne(baseUrl);

    firstRequest.flush(interestResponse);

    const firstRecordId =
      component.interestResult()?.interestRecordId;

    component.processInterest();

    const secondRequest =
      httpTesting.expectOne(baseUrl);

    expect(secondRequest.request.body)
      .toEqual(firstRequest.request.body);

    secondRequest.flush(interestResponse);

    expect(component.interestResult()?.interestRecordId)
      .toBe(firstRecordId);

    expect(component.interestResult()?.interestAmount)
      .toBe(13.33);

    expect(component.processing()).toBe(false);
  });

  // CONCURRENT SUBMISSION

  it('should prevent simultaneous interest requests', () => {

    component.interestForm.setValue({
      accountId: 787,
      month: '2026-11'
    });

    component.processInterest();

    const req = httpTesting.expectOne(baseUrl);

    expect(component.processing()).toBe(true);

    component.processInterest();

    httpTesting.expectNone(baseUrl);

    req.flush(interestResponse);

    expect(component.processing()).toBe(false);
  });

});