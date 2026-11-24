package com.foodorder.websocket.service;

import com.foodorder.websocket.dto.OrderSocketPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Broadcasts order events to WebSocket subscribers.
 *
 * Two channels:
 *
 * 1. ADMIN  → /topic/orders/all
 *    Every new order is sent here regardless of store or vendor.
 *    Admin subscribes once and sees the full real-time order feed.
 *
 * 2. VENDOR → /topic/orders/vendor/{vendorId}
 *    Only orders belonging to stores owned by this vendor are pushed here.
 *    VendorId is extracted from the JWT at connection time, so the vendor
 *    subscribes to their own topic and only sees their orders.
 *
 * Usage in KitchenService (after saving the order):
 *   webSocketService.broadcastOrder(payload, optionalVendorId);
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    private static final String ADMIN_TOPIC  = "/topic/orders/all";
    private static final String VENDOR_TOPIC = "/topic/orders/vendor/";

    /**
     * Push to admin channel — receives all orders.
     */
    public void broadcastToAdmin(OrderSocketPayload payload) {
        messagingTemplate.convertAndSend(ADMIN_TOPIC, payload);
        log.info("[WS] Broadcast to admin | orderId={}", payload.getOrderId());
    }

    /**
     * Push to vendor-specific channel — only orders for their stores.
     * vendorId comes from Store.vendor.id resolved by KitchenService.
     */
    public void broadcastToVendor(String vendorId, OrderSocketPayload payload) {
        messagingTemplate.convertAndSend(VENDOR_TOPIC + vendorId, payload);
        log.info("[WS] Broadcast to vendor={} | orderId={}", vendorId, payload.getOrderId());
    }
}
