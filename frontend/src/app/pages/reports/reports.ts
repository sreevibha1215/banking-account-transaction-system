import { Component, inject, signal } from '@angular/core';

import { FormsModule } from '@angular/forms';
import { DecimalPipe } from '@angular/common';

import { AccountService } from '../../services/account.service';

import { TransactionResponse } from '../../models/transaction';
import { InterestResponse } from '../../models/interest';

@Component({
  selector: 'app-reports',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './reports.html',
  styleUrl: './reports.css'
})
export class Reports {

  private readonly accountService =
    inject(AccountService);

  accountId: number | null = null;

  reportAccountId = signal<number | null>(null);

  transactions =
    signal<TransactionResponse[] | null>(null);

  interestRecords =
    signal<InterestResponse[] | null>(null);

  errorMessage = signal('');

  loading = signal(false);

  // COMMON VALIDATION

  private isValidAccountId(): boolean {

    return this.accountId !== null &&
      Number.isSafeInteger(this.accountId) &&
      this.accountId > 0;
  }

  // CLEAR PREVIOUS REPORT

  private clearReports(): void {

    this.transactions.set(null);
    this.interestRecords.set(null);
    this.reportAccountId.set(null);
    this.errorMessage.set('');
  }

  // TRANSACTION HISTORY

  getTransactionHistory(): void {

    if (this.loading()) {
      return;
    }

    this.clearReports();

    if (!this.isValidAccountId()) {

      this.errorMessage.set(
        'Please enter a valid account ID.'
      );

      return;
    }

    const accountId = this.accountId!;

    this.loading.set(true);

    this.accountService
      .getTransactionHistory(accountId)
      .subscribe({

        next: (response) => {

          this.transactions.set(response);
          this.reportAccountId.set(accountId);
          this.loading.set(false);

        },

        error: (error) => {

          this.errorMessage.set(
            error.error?.message ||
            'Unable to retrieve transaction history.'
          );

          this.loading.set(false);

        }

      });
  }

  // INTEREST HISTORY

  getInterestHistory(): void {

    if (this.loading()) {
      return;
    }

    this.clearReports();

    if (!this.isValidAccountId()) {

      this.errorMessage.set(
        'Please enter a valid account ID.'
      );

      return;
    }

    const accountId = this.accountId!;

    this.loading.set(true);

    this.accountService
      .getInterestHistory(accountId)
      .subscribe({

        next: (response) => {

          this.interestRecords.set(response);
          this.reportAccountId.set(accountId);
          this.loading.set(false);

        },

        error: (error) => {

          this.errorMessage.set(
            error.error?.message ||
            'Unable to retrieve interest history.'
          );

          this.loading.set(false);

        }

      });
  }
}