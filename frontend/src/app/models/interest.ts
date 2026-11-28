export interface InterestProcessRequest {
  accountId: number;
  interestMonth: string;
}

export interface InterestResponse {
  interestRecordId: number;
  accountId: number;
  interestMonth: string;
  eligibleBalance: number;
  annualRate: number;
  interestAmount: number;
}