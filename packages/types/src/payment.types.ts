// Mirrors payment-service (see payment-service/README.md)
export type PaymentStatus =
  | 'INITIATED'
  | 'GATEWAY_CREATED'
  | 'SUCCESS'
  | 'FAILED'
  | 'EXPIRED'
  | 'REFUNDED';

export interface PaymentIntentRequest {
  orderId: string;
  amount: number; // rupees
}

export interface PaymentIntentResponse {
  paymentKey: string;
  gatewayOrderId: string;
  amount: number; // paise, passed straight to Razorpay Checkout
  currency: string;
  status: PaymentStatus;
}

export interface PaymentStatusResponse {
  paymentKey: string;
  orderId: string;
  status: PaymentStatus;
}
