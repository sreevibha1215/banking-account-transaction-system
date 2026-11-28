import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DecimalPipe } from '@angular/common';

import { AccountService } from '../../services/account.service';
import {
  BalanceResponse,
  TransactionSummary
} from '../../models/account';
@Component({
  selector: 'app-dashboard',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard {

  private readonly accountService = inject(AccountService);

  accountId: number | null = null;

  balanceResponse = signal<BalanceResponse | null>(null);
  errorMessage = signal('');
  loading = signal(false);
summaryResponse = signal<TransactionSummary | null>(null);

summaryError = signal('');

summaryLoading = signal(false);
  getBalance(): void {

    this.balanceResponse.set(null);
    this.errorMessage.set('');

    if (!this.accountId ||
        !Number.isSafeInteger(this.accountId) ||
        this.accountId <= 0) {
      this.errorMessage.set('Please enter a valid account ID.');
      return;
    }

    this.loading.set(true);

    this.accountService.getBalance(this.accountId).subscribe({

      next: (response) => {
        this.balanceResponse.set(response);
        this.loading.set(false);
      },

      error: (error) => {
        this.errorMessage.set(
          error.error?.message || 'Unable to retrieve account balance.'
        );
        this.loading.set(false);
      }

    });
  }
  getSummary(): void {

  if (this.summaryLoading()) {
    return;
  }

  this.summaryResponse.set(null);
  this.summaryError.set('');

  if (
    !this.accountId ||
    !Number.isSafeInteger(this.accountId) ||
    this.accountId <= 0
  ) {

    this.summaryError.set(
      'Please enter a valid account ID.'
    );

    return;
  }

  this.summaryLoading.set(true);

  this.accountService
    .getSummary(this.accountId)
    .subscribe({

      next: (response) => {

        this.summaryResponse.set(response);
        this.summaryLoading.set(false);

      },

      error: (error) => {

        this.summaryError.set(
          error.error?.message ||
          'Unable to retrieve transaction summary.'
        );

        this.summaryLoading.set(false);

      }

    });
}
}