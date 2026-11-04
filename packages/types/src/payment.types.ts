// Planned payment-service contract (not in the backend yet)
export type PaymentStatus = 'INITIATED' | 'GATEWAY_CREATED' | 'SUCCESS' | 'FAILED' | 'REFUNDED';

export interface PaymentIntentRequest {
  orderId: string;
  amount: number;
}

export interface PaymentIntentResponse {
  paymentKey: string;
  gatewayOrderId: string;
  amount: number;
  currency: string;
  status: PaymentStatus;
}

export interface PaymentStatusResponse {
  paymentKey: string;
  orderId: string;
  status: PaymentStatus;
}
