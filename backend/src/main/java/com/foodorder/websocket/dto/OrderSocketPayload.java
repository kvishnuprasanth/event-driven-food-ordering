package com.foodorder.websocket.dto;

import com.foodorder.order.model.OrderStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * Payload pushed to WebSocket subscribers on every new order.
 *
 * Admin channel  → /topic/orders/all          (receives every order)
 * Vendor channel → /topic/orders/vendor/{id}  (receives only orders for their stores)
 */
@Data
@Builder
public class OrderSocketPayload {
    private String orderId;
    private String customerId;
    private String restaurantId;
    private String storeName;       // populated if restaurantId maps to a known Store
    private String vendorId;        // populated if store is found
    private List<String> items;
    private double totalAmount;
    private OrderStatus status;
    private Instant receivedAt;
}
