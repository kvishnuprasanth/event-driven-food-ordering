import { getApiClient } from './axios';
import type { PlaceOrderRequest, PlaceOrderResponse } from '@food-ordering/types';

export const orderApi = {
  // Backend replies 202 Accepted; processing continues asynchronously via Kafka
  place: (payload: PlaceOrderRequest) =>
    getApiClient().post<PlaceOrderResponse>('/api/orders', payload),
};
