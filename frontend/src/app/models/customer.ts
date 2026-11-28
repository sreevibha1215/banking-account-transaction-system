export interface CustomerRegistrationRequest {
  fullName: string;
  email: string;
  phoneNumber: string;
  customerType: 'RESIDENT' | 'NRI';
}

export interface KycUpdateRequest {
  kycStatus: 'VERIFIED' | 'REJECTED';
}

export interface CustomerResponse {
  customerId: number;
  fullName: string;
  email: string;
  phoneNumber: string;
  customerType: string;
  kycStatus: string;
}