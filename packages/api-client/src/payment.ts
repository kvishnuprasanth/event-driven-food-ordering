import { getApiClient } from './axios';
import type {
  PaymentIntentRequest,
  PaymentIntentResponse,
  PaymentStatusResponse,
} from '@smartfood/types';

// Planned payment-service endpoints. The Idempotency-Key is generated once per
// checkout attempt and reused on retries so the backend never double-charges.
export const paymentApi = {
  createIntent: (payload: PaymentIntentRequest, idempotencyKey: string) =>
    getApiClient().post<PaymentIntentResponse>('/api/payments/intent', payload, {
      headers: { 'Idempotency-Key': idempotencyKey },
    }),

  getStatus: (paymentKey: string) =>
    getApiClient().get<PaymentStatusResponse>(`/api/payments/${paymentKey}`),
};
