import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';

import {
  ReactiveFormsModule,
  FormBuilder,
  Validators
} from '@angular/forms';

import { AccountService } from '../../services/account.service';

import {
  IndividualAccountRequest,
  JointAccountRequest,
  AccountResponse
} from '../../models/account';

@Component({
  selector: 'app-accounts',
  imports: [ReactiveFormsModule, DecimalPipe],
  templateUrl: './accounts.html',
  styleUrls: [
  '../../shared/banking-forms.css',
  './accounts.css'
]
})
export class Accounts {

  private readonly fb = inject(FormBuilder);
  private readonly accountService = inject(AccountService);

  individualForm = this.fb.nonNullable.group({

    customerId: [
      0,
      [
        Validators.required,
        Validators.min(1),
        Validators.pattern(/^[1-9]\d*$/)
      ]
    ],

    accountType:
      this.fb.nonNullable.control<
        'SAVINGS' | 'CURRENT' | 'NRE' | 'NRO'
      >('SAVINGS', Validators.required)
  });

  individualAccount = signal<AccountResponse | null>(null);
  individualError = signal('');
  creatingIndividual = signal(false);
jointForm = this.fb.nonNullable.group({

  primaryCustomerId: [
    0,
    [
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^[1-9]\d*$/)
    ]
  ],

  secondaryCustomerId: [
    0,
    [
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^[1-9]\d*$/)
    ]
  ],

  accountType:
    this.fb.nonNullable.control<'SAVINGS' | 'CURRENT'>(
      'SAVINGS',
      Validators.required
    ),

  primaryConsent: [
    false,
    Validators.requiredTrue
  ],

  secondaryConsent: [
    false,
    Validators.requiredTrue
  ]
});

jointAccount = signal<AccountResponse | null>(null);
jointError = signal('');
creatingJoint = signal(false);
  createIndividualAccount(): void {

    if (this.creatingIndividual()) {
      return;
    }

    this.individualAccount.set(null);
    this.individualError.set('');

    const request: IndividualAccountRequest =
      this.individualForm.getRawValue();

    if (
      this.individualForm.invalid ||
      !Number.isSafeInteger(request.customerId)
    ) {
      this.individualForm.markAllAsTouched();
      this.individualError.set('Please enter valid account details.');
      return;
    }

    this.creatingIndividual.set(true);

    this.accountService
      .createIndividualAccount(request)
      .subscribe({

        next: (response) => {
          this.individualAccount.set(response);
          this.individualForm.reset();
          this.creatingIndividual.set(false);
        },

        error: (error) => {
          this.individualError.set(
            error.error?.message || 'Account creation failed.'
          );
          this.creatingIndividual.set(false);
        }

      });
  }
  createJointAccount(): void {

  if (this.creatingJoint()) {
    return;
  }

  this.jointAccount.set(null);
  this.jointError.set('');

  const request: JointAccountRequest =
    this.jointForm.getRawValue();

  if (
    this.jointForm.invalid ||
    !Number.isSafeInteger(request.primaryCustomerId) ||
    !Number.isSafeInteger(request.secondaryCustomerId)
  ) {
    this.jointForm.markAllAsTouched();

    this.jointError.set(
      'Please enter valid joint account details and provide both consents.'
    );

    return;
  }

  if (
    request.primaryCustomerId ===
    request.secondaryCustomerId
  ) {
    this.jointError.set(
      'Joint account requires two distinct customers.'
    );

    return;
  }

  this.creatingJoint.set(true);

  this.accountService
    .createJointAccount(request)
    .subscribe({

      next: (response) => {
        this.jointAccount.set(response);
        this.jointForm.reset();
        this.creatingJoint.set(false);
      },

      error: (error) => {
        this.jointError.set(
          error.error?.message ||
          'Joint account creation failed.'
        );

        this.creatingJoint.set(false);
      }

    });
}
}