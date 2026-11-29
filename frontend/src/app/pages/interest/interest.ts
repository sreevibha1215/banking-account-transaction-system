import { Component, inject, signal } from '@angular/core';

import { DecimalPipe } from '@angular/common';

import {
  ReactiveFormsModule,
  FormBuilder,
  Validators
} from '@angular/forms';

import { InterestService } from '../../services/interest.service';

import {
  InterestProcessRequest,
  InterestResponse
} from '../../models/interest';

@Component({
  selector: 'app-interest',
  imports: [ReactiveFormsModule, DecimalPipe],
  templateUrl: './interest.html',
  styleUrls: [
  '../../shared/banking-forms.css',
  './interest.css'
]
})
export class Interest {

  private readonly fb = inject(FormBuilder);

  private readonly interestService =
    inject(InterestService);

  private readonly today = new Date();

  readonly currentMonth =
    `${this.today.getFullYear()}-${String(
      this.today.getMonth() + 1
    ).padStart(2, '0')}`;

  interestForm = this.fb.nonNullable.group({

    accountId: [
      0,
      [
        Validators.required,
        Validators.min(1),
        Validators.pattern(/^[1-9]\d*$/)
      ]
    ],

    month: [
      this.currentMonth,
      [
        Validators.required,
        Validators.pattern(/^\d{4}-(0[1-9]|1[0-2])$/)
      ]
    ]
  });

  interestResult = signal<InterestResponse | null>(null);

  interestError = signal('');

  processing = signal(false);

  processInterest(): void {

    if (this.processing()) {
      return;
    }

    this.interestResult.set(null);
    this.interestError.set('');

    const { accountId, month } =
      this.interestForm.getRawValue();

    if (
      this.interestForm.invalid ||
      !Number.isSafeInteger(accountId)
    ) {

      this.interestForm.markAllAsTouched();

      this.interestError.set(
        'Please enter valid interest processing details.'
      );

      return;
    }

    if (month > this.currentMonth) {

      this.interestError.set(
        'Cannot process interest for a future month.'
      );

      return;
    }

    const request: InterestProcessRequest = {
      accountId,
      interestMonth: `${month}-01`
    };

    this.processing.set(true);

    this.interestService
      .processInterest(request)
      .subscribe({

        next: (response) => {

          this.interestResult.set(response);
          this.processing.set(false);
        },

        error: (error) => {

          this.interestError.set(
            error.error?.message ||
            'Interest processing failed. Retry using the same account and month.'
          );

          this.processing.set(false);
        }

      });
  }
}