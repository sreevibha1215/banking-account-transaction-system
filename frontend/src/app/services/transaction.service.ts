import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  BankingTransactionRequest,
  TransferRequest,
  TransactionResponse
} from '../models/transaction';

@Injectable({
  providedIn: 'root'
})
export class TransactionService {

  private readonly http = inject(HttpClient);

  private readonly baseUrl =
    'http://localhost:8080/api/transactions';

  deposit(
    request: BankingTransactionRequest
  ): Observable<TransactionResponse> {

    return this.http.post<TransactionResponse>(
      `${this.baseUrl}/deposit`,
      request
    );
  }

  withdraw(
    request: BankingTransactionRequest
  ): Observable<TransactionResponse> {

    return this.http.post<TransactionResponse>(
      `${this.baseUrl}/withdraw`,
      request
    );
  }

  transfer(
    request: TransferRequest
  ): Observable<TransactionResponse[]> {

    return this.http.post<TransactionResponse[]>(
      `${this.baseUrl}/transfer`,
      request
    );
  }
}