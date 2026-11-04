import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { getAccessToken, getBaseUrl } from './axios';

// Subscribes to a STOMP topic on the backend's /ws SockJS endpoint.
// Returns an unsubscribe function suitable for a useEffect cleanup.
export function subscribeTopic<T>(topic: string, onMessage: (payload: T) => void): () => void {
  const token = getAccessToken();

  const client = new Client({
    webSocketFactory: () => new SockJS(`${getBaseUrl()}/ws`),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 5_000,
    onConnect: () => {
      client.subscribe(topic, (msg) => onMessage(JSON.parse(msg.body) as T));
    },
  });

  client.activate();
  return () => void client.deactivate();
}

export const topics = {
  vendorOrders: (vendorId: string) => `/topic/orders/vendor/${vendorId}`,
  allOrders: '/topic/orders/all',
  // Planned: backend does not publish per-customer updates yet
  customerOrders: (customerId: string) => `/topic/orders/customer/${customerId}`,
};
