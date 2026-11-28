import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CustomerRegistrationRequest,
  KycUpdateRequest,
  CustomerResponse
} from '../models/customer';

@Injectable({
  providedIn: 'root'
})
export class CustomerService {

  private readonly http = inject(HttpClient);

  private readonly baseUrl =
    'http://localhost:8080/api/customers';

  registerCustomer(
    request: CustomerRegistrationRequest
  ): Observable<CustomerResponse> {

    return this.http.post<CustomerResponse>(
      this.baseUrl,
      request
    );
  }

  updateKycStatus(
    customerId: number,
    request: KycUpdateRequest
  ): Observable<CustomerResponse> {

    return this.http.patch<CustomerResponse>(
      `${this.baseUrl}/${customerId}/kyc`,
      request
    );
  }
}