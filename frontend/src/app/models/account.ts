export interface IndividualAccountRequest {
  customerId: number;
  accountType: 'SAVINGS' | 'CURRENT' | 'NRE' | 'NRO';
}

export interface JointAccountRequest {
  primaryCustomerId: number;
  secondaryCustomerId: number;
  accountType: 'SAVINGS' | 'CURRENT';
  primaryConsent: boolean;
  secondaryConsent: boolean;
}

export interface AccountResponse {
  accountId: number;
  accountNumber: string;
  accountType: string;
  ownershipType: string;
  balance: number;
  status: string;
}

export interface BalanceResponse {
  accountId: number;
  balance: number;
}

export interface TransactionSummary {
  accountId: number;
  transactionCount: number;
  totalCredits: number;
  totalDebits: number;
  netAmount: number;
}