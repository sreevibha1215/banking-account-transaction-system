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
});