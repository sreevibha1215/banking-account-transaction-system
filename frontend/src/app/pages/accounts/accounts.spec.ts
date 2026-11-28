import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';

import {
  provideHttpClientTesting,
  HttpTestingController
} from '@angular/common/http/testing';

import { Accounts } from './accounts';

describe('Accounts', () => {

  let component: Accounts;
  let fixture: ComponentFixture<Accounts>;
  let httpTesting: HttpTestingController;

  const baseUrl = 'http://localhost:8080/api/accounts';

  const individualResponse = {
    accountId: 786,
    accountNumber: 'ACCINDIVIDUAL01',
    accountType: 'SAVINGS',
    ownershipType: 'INDIVIDUAL',
    balance: 0,
    status: 'ACTIVE'
  };

  const jointResponse = {
    accountId: 787,
    accountNumber: 'ACCJOINT000001',
    accountType: 'SAVINGS',
    ownershipType: 'JOINT',
    balance: 0,
    status: 'ACTIVE'
  };

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Accounts);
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

  it('should reject an invalid individual customer ID', () => {

    component.individualForm.controls.customerId.setValue(0);

    component.createIndividualAccount();

    expect(component.individualError())
      .toBe('Please enter valid account details.');

    httpTesting.expectNone(`${baseUrl}/individual`);
  });

  it('should create an individual account successfully', () => {

    component.individualForm.setValue({
      customerId: 757,
      accountType: 'SAVINGS'
    });

    component.createIndividualAccount();

    const req = httpTesting.expectOne(
      `${baseUrl}/individual`
    );

    expect(req.request.method).toBe('POST');

    expect(req.request.body).toEqual({
      customerId: 757,
      accountType: 'SAVINGS'
    });

    req.flush(individualResponse, {
      status: 201,
      statusText: 'Created'
    });

    expect(component.individualAccount())
      .toEqual(individualResponse);

    expect(component.creatingIndividual()).toBe(false);
  });

  it('should display account eligibility error', () => {

    component.individualForm.setValue({
      customerId: 757,
      accountType: 'NRE'
    });

    component.createIndividualAccount();

    const req = httpTesting.expectOne(
      `${baseUrl}/individual`
    );

    const message =
      'Resident customers can open SAVINGS or CURRENT accounts only';

    req.flush(
      { message },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.individualError()).toBe(message);
    expect(component.creatingIndividual()).toBe(false);
  });

  it('should reject missing joint consent', () => {

    component.jointForm.setValue({
      primaryCustomerId: 757,
      secondaryCustomerId: 504,
      accountType: 'SAVINGS',
      primaryConsent: true,
      secondaryConsent: false
    });

    component.createJointAccount();

    expect(component.jointError()).toBe(
      'Please enter valid joint account details and provide both consents.'
    );

    httpTesting.expectNone(`${baseUrl}/joint`);
  });

  it('should reject the same customer twice', () => {

    component.jointForm.setValue({
      primaryCustomerId: 757,
      secondaryCustomerId: 757,
      accountType: 'SAVINGS',
      primaryConsent: true,
      secondaryConsent: true
    });

    component.createJointAccount();

    expect(component.jointError()).toBe(
      'Joint account requires two distinct customers.'
    );

    httpTesting.expectNone(`${baseUrl}/joint`);
  });

  it('should create a joint account successfully', () => {

    const request = {
      primaryCustomerId: 757,
      secondaryCustomerId: 504,
      accountType: 'SAVINGS' as const,
      primaryConsent: true,
      secondaryConsent: true
    };

    component.jointForm.setValue(request);

    component.createJointAccount();

    const req = httpTesting.expectOne(
      `${baseUrl}/joint`
    );

    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);

    req.flush(jointResponse, {
      status: 201,
      statusText: 'Created'
    });

    expect(component.jointAccount())
      .toEqual(jointResponse);

    expect(component.creatingJoint()).toBe(false);
  });

  it('should display joint customer not found error', () => {

    component.jointForm.setValue({
      primaryCustomerId: 757,
      secondaryCustomerId: 999999,
      accountType: 'SAVINGS',
      primaryConsent: true,
      secondaryConsent: true
    });

    component.createJointAccount();

    const req = httpTesting.expectOne(
      `${baseUrl}/joint`
    );

    req.flush(
      { message: 'Customer not found' },
      { status: 400, statusText: 'Bad Request' }
    );

    expect(component.jointError())
      .toBe('Customer not found');

    expect(component.creatingJoint()).toBe(false);
  });
});