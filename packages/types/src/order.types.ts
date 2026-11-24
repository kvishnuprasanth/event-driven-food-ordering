// PLACED/ACCEPTED/PREPARING/DELIVERED exist in the backend today;
// the rest come with the planned order state machine.
export type OrderStatus =
  | 'PLACED'
  | 'PAYMENT_PENDING'
  | 'PAID'
  | 'PAYMENT_FAILED'
  | 'ACCEPTED'
  | 'PREPARING'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'REFUNDED';

export interface PlaceOrderRequest {
  customerId: string;
  restaurantId: string;
  items: string[];
  totalAmount: number;
}

export interface PlaceOrderResponse {
  orderId: string;
  status: OrderStatus;
  message: string;
}

// Mirrors backend OrderSocketPayload pushed over STOMP (/topic/orders/...)
export interface OrderSocketPayload {
  orderId: string;
  customerId: string;
  restaurantId: string;
  storeName?: string;
  vendorId?: string;
  items: string[];
  totalAmount: number;
  status: OrderStatus;
  receivedAt: string;
}
