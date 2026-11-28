import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { TransactionResponse } from '../models/transaction';
import { InterestResponse } from '../models/interest';

import {
  IndividualAccountRequest,
  JointAccountRequest,
  AccountResponse,
  BalanceResponse,
  TransactionSummary
} from '../models/account';

@Injectable({
  providedIn: 'root'
})
export class AccountService {

  private readonly http = inject(HttpClient);

  private readonly baseUrl =
    'http://localhost:8080/api/accounts';

  createIndividualAccount(
    request: IndividualAccountRequest
  ): Observable<AccountResponse> {

    return this.http.post<AccountResponse>(
      `${this.baseUrl}/individual`,
      request
    );
  }

  createJointAccount(
    request: JointAccountRequest
  ): Observable<AccountResponse> {

    return this.http.post<AccountResponse>(
      `${this.baseUrl}/joint`,
      request
    );
  }

  getBalance(
    accountId: number
  ): Observable<BalanceResponse> {

    return this.http.get<BalanceResponse>(
      `${this.baseUrl}/${accountId}/balance`
    );
  }

  getSummary(
    accountId: number
  ): Observable<TransactionSummary> {

    return this.http.get<TransactionSummary>(
      `${this.baseUrl}/${accountId}/summary`
    );
  }
  getTransactionHistory(
  accountId: number
): Observable<TransactionResponse[]> {

  return this.http.get<TransactionResponse[]>(
    `${this.baseUrl}/${accountId}/transactions`
  );
}
getInterestHistory(
  accountId: number
): Observable<InterestResponse[]> {

  return this.http.get<InterestResponse[]>(
    `${this.baseUrl}/${accountId}/interest`
  );
}
}