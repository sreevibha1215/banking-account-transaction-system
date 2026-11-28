import { ComponentFixture, TestBed } from '@angular/core/testing';

import { provideHttpClient } from '@angular/common/http';

import {
  provideHttpClientTesting,
  HttpTestingController
} from '@angular/common/http/testing';

import { Customers } from './customers';

describe('Customers', () => {

  let component: Customers;
  let fixture: ComponentFixture<Customers>;
  let httpTesting: HttpTestingController;

  const baseUrl = 'http://localhost:8080/api/customers';

  const customer = {
    customerId: 757,
    fullName: 'Test Customer',
    email: 'test@example.com',
    phoneNumber: '9000000001',
    customerType: 'RESIDENT',
    kycStatus: 'PENDING'
  };

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [Customers],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Customers);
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

  it('should reject an empty registration form', () => {

    component.registerCustomer();

    expect(component.registrationError())
      .toBe('Please enter valid customer details.');

    httpTesting.expectNone(baseUrl);
  });

  it('should register a customer successfully', () => {

    component.registrationForm.setValue({
      fullName: 'Test Customer',
      email: 'test@example.com',
      phoneNumber: '9000000001',
      customerType: 'RESIDENT'
    });

    component.registerCustomer();

    const req = httpTesting.expectOne(baseUrl);

    expect(req.request.method).toBe('POST');

    expect(req.request.body).toEqual({
      fullName: 'Test Customer',
      email: 'test@example.com',
      phoneNumber: '9000000001',
      customerType: 'RESIDENT'
    });

    req.flush(customer, {
      status: 201,
      statusText: 'Created'
    });

    expect(component.registeredCustomer()).toEqual(customer);
    expect(component.registering()).toBe(false);
  });

  it('should display duplicate email error', () => {

    component.registrationForm.setValue({
      fullName: 'Test Customer',
      email: 'test@example.com',
      phoneNumber: '9000000001',
      customerType: 'RESIDENT'
    });

    component.registerCustomer();

    const req = httpTesting.expectOne(baseUrl);

    req.flush(
      { message: 'Email is already registered' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.registrationError())
      .toBe('Email is already registered');

    expect(component.registering()).toBe(false);
  });

  it('should reject an invalid KYC customer ID', () => {

    component.kycForm.controls.customerId.setValue(0);

    component.updateKyc();

    expect(component.kycError())
      .toBe('Please enter valid KYC details.');

    httpTesting.expectNone(`${baseUrl}/0/kyc`);
  });

  it('should update KYC successfully', () => {

    component.kycForm.setValue({
      customerId: 757,
      kycStatus: 'VERIFIED'
    });

    component.updateKyc();

    const req = httpTesting.expectOne(
      `${baseUrl}/757/kyc`
    );

    expect(req.request.method).toBe('PATCH');

    expect(req.request.body).toEqual({
      kycStatus: 'VERIFIED'
    });

    req.flush({
      ...customer,
      kycStatus: 'VERIFIED'
    });

    expect(component.updatedCustomer()?.kycStatus)
      .toBe('VERIFIED');

    expect(component.updatingKyc()).toBe(false);
  });

  it('should display customer not found error', () => {

    component.kycForm.setValue({
      customerId: 999999,
      kycStatus: 'VERIFIED'
    });

    component.updateKyc();

    const req = httpTesting.expectOne(
      `${baseUrl}/999999/kyc`
    );

    req.flush(
      { message: 'Customer not found' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.kycError())
      .toBe('Customer not found');

    expect(component.updatingKyc()).toBe(false);
  });
});