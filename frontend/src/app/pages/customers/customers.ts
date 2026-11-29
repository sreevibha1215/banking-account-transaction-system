import { Component, inject, signal } from '@angular/core';

import {
  ReactiveFormsModule,
  FormBuilder,
  Validators
} from '@angular/forms';

import { CustomerService } from '../../services/customer.service';

import {
  CustomerRegistrationRequest,
  CustomerResponse,
  KycUpdateRequest
} from '../../models/customer';

@Component({
  selector: 'app-customers',
  imports: [ReactiveFormsModule],
  templateUrl: './customers.html',
  styleUrls: [
  '../../shared/banking-forms.css',
  './customers.css'
]
})
export class Customers {

  private readonly fb = inject(FormBuilder);
  private readonly customerService = inject(CustomerService);

  registrationForm = this.fb.nonNullable.group({

    fullName: [
      '',
      [Validators.required, Validators.maxLength(100)]
    ],

    email: [
      '',
      [
        Validators.required,
        Validators.email,
        Validators.maxLength(255)
      ]
    ],

    phoneNumber: [
      '',
      [Validators.required, Validators.maxLength(20)]
    ],

    customerType:
      this.fb.nonNullable.control<'RESIDENT' | 'NRI'>(
        'RESIDENT',
        Validators.required
      )
  });

  registeredCustomer = signal<CustomerResponse | null>(null);
  registrationError = signal('');
  registering = signal(false);
  kycForm = this.fb.nonNullable.group({

  customerId: [
    0,
    [
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^[1-9]\d*$/)
    ]
  ],

  kycStatus:
    this.fb.nonNullable.control<'VERIFIED' | 'REJECTED'>(
      'VERIFIED',
      Validators.required
    )
});

updatedCustomer = signal<CustomerResponse | null>(null);
kycError = signal('');
updatingKyc = signal(false);

  registerCustomer(): void {

    if (this.registering()) {
      return;
    }

    this.registeredCustomer.set(null);
    this.registrationError.set('');

    if (this.registrationForm.invalid) {
      this.registrationForm.markAllAsTouched();
      this.registrationError.set('Please enter valid customer details.');
      return;
    }

    const request: CustomerRegistrationRequest =
      this.registrationForm.getRawValue();

    this.registering.set(true);

    this.customerService.registerCustomer(request).subscribe({

      next: (response) => {
        this.registeredCustomer.set(response);
        this.registrationForm.reset();
        this.registering.set(false);
      },

      error: (error) => {
        this.registrationError.set(
          error.error?.message || 'Customer registration failed.'
        );
        this.registering.set(false);
      }

    });
  }
  updateKyc(): void {

  if (this.updatingKyc()) {
    return;
  }

  this.updatedCustomer.set(null);
  this.kycError.set('');

  if (this.kycForm.invalid) {
    this.kycForm.markAllAsTouched();
    this.kycError.set('Please enter valid KYC details.');
    return;
  }

  const { customerId, kycStatus } =
    this.kycForm.getRawValue();

  const request: KycUpdateRequest = {
    kycStatus
  };

  this.updatingKyc.set(true);

  this.customerService
    .updateKycStatus(customerId, request)
    .subscribe({

      next: (response) => {
        this.updatedCustomer.set(response);
        this.kycForm.reset();
        this.updatingKyc.set(false);
      },

      error: (error) => {
        this.kycError.set(
          error.error?.message || 'KYC update failed.'
        );
        this.updatingKyc.set(false);
      }

    });
}
}