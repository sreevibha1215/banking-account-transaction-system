import {
  Component,
  inject,
  signal,
  computed
} from '@angular/core';

import { DecimalPipe } from '@angular/common';

import {
  ReactiveFormsModule,
  FormBuilder,
  Validators
} from '@angular/forms';

import { TransactionService } from '../../services/transaction.service';

import {
  BankingTransactionRequest,
  TransferRequest,
  TransactionResponse
} from '../../models/transaction';

@Component({
  selector: 'app-transactions',
  imports: [ReactiveFormsModule, DecimalPipe],
  templateUrl: './transactions.html',
  styleUrls: [
  '../../shared/banking-forms.css',
  './transactions.css'
]
})
export class Transactions {

  private readonly fb = inject(FormBuilder);

  private readonly transactionService =
    inject(TransactionService);

  // ==========================================
  // DEPOSIT FORM
  // ==========================================

  depositForm = this.fb.nonNullable.group({

    accountId: [
      0,
      [
        Validators.required,
        Validators.min(1),
        Validators.pattern(/^[1-9]\d*$/)
      ]
    ],

    amount: [
      0,
      [
        Validators.required,
        Validators.min(0.01),
        Validators.max(999999999999.99),
        Validators.pattern(/^\d+(\.\d{1,2})?$/)
      ]
    ]
  });

  depositResult = signal<TransactionResponse | null>(null);
  depositError = signal('');
  depositing = signal(false);

  private pendingDeposit: BankingTransactionRequest | null = null;

  // ==========================================
  // WITHDRAWAL FORM
  // ==========================================

  withdrawalForm = this.fb.nonNullable.group({

    accountId: [
      0,
      [
        Validators.required,
        Validators.min(1),
        Validators.pattern(/^[1-9]\d*$/)
      ]
    ],

    amount: [
      0,
      [
        Validators.required,
        Validators.min(0.01),
        Validators.max(999999999999.99),
        Validators.pattern(/^\d+(\.\d{1,2})?$/)
      ]
    ]
  });

  withdrawalResult = signal<TransactionResponse | null>(null);
  withdrawalError = signal('');
  withdrawing = signal(false);

  private pendingWithdrawal: BankingTransactionRequest | null = null;

  // ==========================================
  // TRANSFER FORM
  // ==========================================

  transferForm = this.fb.nonNullable.group({

    senderAccountId: [
      0,
      [
        Validators.required,
        Validators.min(1),
        Validators.pattern(/^[1-9]\d*$/)
      ]
    ],

    receiverAccountId: [
      0,
      [
        Validators.required,
        Validators.min(1),
        Validators.pattern(/^[1-9]\d*$/)
      ]
    ],

    amount: [
      0,
      [
        Validators.required,
        Validators.min(0.01),
        Validators.max(999999999999.99),
        Validators.pattern(/^\d+(\.\d{1,2})?$/)
      ]
    ]
  });

  transferResult = signal<TransactionResponse[]>([]);
  transferError = signal('');
  transferring = signal(false);

  private pendingTransfer: TransferRequest | null = null;

  // ==========================================
  // SHARED OPERATION LOCK
  // ==========================================

  activeOperation = signal<
    'DEPOSIT' | 'WITHDRAWAL' | 'TRANSFER' | null
  >(null);

  depositBlocked = computed(() =>
    this.depositing() ||
    (
      this.activeOperation() !== null &&
      this.activeOperation() !== 'DEPOSIT'
    )
  );

  withdrawalBlocked = computed(() =>
    this.withdrawing() ||
    (
      this.activeOperation() !== null &&
      this.activeOperation() !== 'WITHDRAWAL'
    )
  );

  transferBlocked = computed(() =>
    this.transferring() ||
    (
      this.activeOperation() !== null &&
      this.activeOperation() !== 'TRANSFER'
    )
  );

  // ==========================================
  // DEPOSIT METHOD
  // ==========================================

  deposit(): void {

    if (this.depositBlocked()) {
      return;
    }

    this.depositResult.set(null);
    this.depositError.set('');

    const { accountId, amount } =
      this.depositForm.getRawValue();

    if (
      this.depositForm.invalid ||
      !Number.isSafeInteger(accountId)
    ) {
      this.depositForm.markAllAsTouched();

      this.depositError.set(
        'Please enter valid deposit details.'
      );

      return;
    }

    if (
      this.pendingDeposit &&
      (
        this.pendingDeposit.accountId !== accountId ||
        this.pendingDeposit.amount !== amount
      )
    ) {
      this.depositError.set(
        'Retry the previous deposit with its original details first.'
      );

      return;
    }

    if (!this.pendingDeposit) {

      this.pendingDeposit = {
        requestId: `DEP-${crypto.randomUUID()}`,
        accountId,
        amount
      };
    }

    this.activeOperation.set('DEPOSIT');
    this.depositing.set(true);

    this.transactionService
      .deposit(this.pendingDeposit)
      .subscribe({

        next: (response) => {

          this.depositResult.set(response);

          this.pendingDeposit = null;
          this.activeOperation.set(null);

          this.depositForm.reset();
          this.depositing.set(false);
        },

        error: (error) => {

          this.depositError.set(
            error.error?.message ||
            'Deposit result uncertain. Retry with the same details.'
          );

          if (error.status === 400) {
            this.pendingDeposit = null;
            this.activeOperation.set(null);
          }

          this.depositing.set(false);
        }

      });
  }

  // ==========================================
  // WITHDRAWAL METHOD
  // ==========================================

  withdraw(): void {

    if (this.withdrawalBlocked()) {
      return;
    }

    this.withdrawalResult.set(null);
    this.withdrawalError.set('');

    const { accountId, amount } =
      this.withdrawalForm.getRawValue();

    if (
      this.withdrawalForm.invalid ||
      !Number.isSafeInteger(accountId)
    ) {
      this.withdrawalForm.markAllAsTouched();

      this.withdrawalError.set(
        'Please enter valid withdrawal details.'
      );

      return;
    }

    if (
      this.pendingWithdrawal &&
      (
        this.pendingWithdrawal.accountId !== accountId ||
        this.pendingWithdrawal.amount !== amount
      )
    ) {
      this.withdrawalError.set(
        'Retry the previous withdrawal with its original details first.'
      );

      return;
    }

    if (!this.pendingWithdrawal) {

      this.pendingWithdrawal = {
        requestId: `WDR-${crypto.randomUUID()}`,
        accountId,
        amount
      };
    }

    this.activeOperation.set('WITHDRAWAL');
    this.withdrawing.set(true);

    this.transactionService
      .withdraw(this.pendingWithdrawal)
      .subscribe({

        next: (response) => {

          this.withdrawalResult.set(response);

          this.pendingWithdrawal = null;
          this.activeOperation.set(null);

          this.withdrawalForm.reset();
          this.withdrawing.set(false);
        },

        error: (error) => {

          this.withdrawalError.set(
            error.error?.message ||
            'Withdrawal result uncertain. Retry with the same details.'
          );

          if (error.status === 400) {
            this.pendingWithdrawal = null;
            this.activeOperation.set(null);
          }

          this.withdrawing.set(false);
        }

      });
  }

  // ==========================================
  // FUND TRANSFER METHOD
  // ==========================================

  transfer(): void {

    if (this.transferBlocked()) {
      return;
    }

    this.transferResult.set([]);
    this.transferError.set('');

    const {
      senderAccountId,
      receiverAccountId,
      amount
    } = this.transferForm.getRawValue();

    if (
      this.transferForm.invalid ||
      !Number.isSafeInteger(senderAccountId) ||
      !Number.isSafeInteger(receiverAccountId)
    ) {
      this.transferForm.markAllAsTouched();

      this.transferError.set(
        'Please enter valid transfer details.'
      );

      return;
    }

    if (senderAccountId === receiverAccountId) {

      this.transferError.set(
        'Cannot transfer to the same account.'
      );

      return;
    }

    if (
      this.pendingTransfer &&
      (
        this.pendingTransfer.senderAccountId !== senderAccountId ||
        this.pendingTransfer.receiverAccountId !== receiverAccountId ||
        this.pendingTransfer.amount !== amount
      )
    ) {
      this.transferError.set(
        'Retry the previous transfer with its original details first.'
      );

      return;
    }

    if (!this.pendingTransfer) {

      this.pendingTransfer = {
        requestId: `TRF-${crypto.randomUUID()}`,
        senderAccountId,
        receiverAccountId,
        amount
      };
    }

    this.activeOperation.set('TRANSFER');
    this.transferring.set(true);

    this.transactionService
      .transfer(this.pendingTransfer)
      .subscribe({

        next: (response) => {

          this.transferResult.set(response);

          this.pendingTransfer = null;
          this.activeOperation.set(null);

          this.transferForm.reset();
          this.transferring.set(false);
        },

        error: (error) => {

          this.transferError.set(
            error.error?.message ||
            'Transfer result uncertain. Retry with the same details.'
          );

          if (error.status === 400) {
            this.pendingTransfer = null;
            this.activeOperation.set(null);
          }

          this.transferring.set(false);
        }

      });
  }
}