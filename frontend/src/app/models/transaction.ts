export interface BankingTransactionRequest {
  requestId: string;
  accountId: number;
  amount: number;
}

export interface TransferRequest {
  requestId: string;
  senderAccountId: number;
  receiverAccountId: number;
  amount: number;
}

export interface TransactionResponse {
  transactionId: number;
  operationId: number;
  accountId: number;
  transactionType: 'CREDIT' | 'DEBIT';
  amount: number;
  balanceAfter: number;
}