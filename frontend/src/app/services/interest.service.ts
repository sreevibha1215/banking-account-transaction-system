import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  InterestProcessRequest,
  InterestResponse
} from '../models/interest';

@Injectable({
  providedIn: 'root'
})
export class InterestService {

  private readonly http = inject(HttpClient);

  private readonly baseUrl =
    'http://localhost:8080/api/interest';

  processInterest(
    request: InterestProcessRequest
  ): Observable<InterestResponse> {

    return this.http.post<InterestResponse>(
      `${this.baseUrl}/process`,
      request
    );
  }
}