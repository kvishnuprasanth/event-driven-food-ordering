package com.foodorder.kitchen.service;

import com.foodorder.kitchen.entity.KitchenOrder;
import com.foodorder.kitchen.repository.KitchenOrderRepository;
import com.foodorder.order.model.OrderEvent;
import com.foodorder.order.model.OrderStatus;
import com.foodorder.order.service.OrderProducerService;
import com.foodorder.store.repository.StoreRepository;
import com.foodorder.websocket.dto.OrderSocketPayload;
import com.foodorder.websocket.service.OrderWebSocketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class KitchenService {

    private final KitchenOrderRepository repository;
    private final OrderProducerService producerService;
    private final StoreRepository storeRepository;
    private final OrderWebSocketService webSocketService;

    @Transactional
    public void processIncomingOrder(OrderEvent event) {
        if (repository.existsById(event.getOrderId())) {
            log.warn("Duplicate order detected, skipping | orderId={}", event.getOrderId());
            return;
        }

        KitchenOrder kitchenOrder = KitchenOrder.builder()
                .orderId(event.getOrderId())
                .customerId(event.getCustomerId())
                .restaurantId(event.getRestaurantId())
                .items(event.getItems())
                .totalAmount(event.getTotalAmount())
                .status(OrderStatus.ACCEPTED)
                .receivedAt(event.getEventTimestamp())
                .acceptedAt(Instant.now())
                .build();

        repository.save(kitchenOrder);
        log.info("Saved to Postgres | orderId={} | restaurant={}", event.getOrderId(), event.getRestaurantId());

        // Publish ACCEPTED status back to Kafka
        OrderEvent acceptedEvent = OrderEvent.builder()
                .orderId(event.getOrderId())
                .customerId(event.getCustomerId())
                .restaurantId(event.getRestaurantId())
                .items(event.getItems())
                .totalAmount(event.getTotalAmount())
                .status(OrderStatus.ACCEPTED)
                .eventTimestamp(Instant.now())
                .build();
        producerService.publishStatusEvent(acceptedEvent);

        // ── WebSocket broadcast ───────────────────────────────────────────────
        // Build the base payload (admin always gets this)
        OrderSocketPayload.OrderSocketPayloadBuilder payloadBuilder = OrderSocketPayload.builder()
                .orderId(event.getOrderId())
                .customerId(event.getCustomerId())
                .restaurantId(event.getRestaurantId())
                .items(event.getItems())
                .totalAmount(event.getTotalAmount())
                .status(OrderStatus.ACCEPTED)
                .receivedAt(Instant.now());

        // Try to resolve the store → vendor from restaurantId
        // restaurantId should be a Store UUID when orders are placed through the full system
        storeRepository.findById(event.getRestaurantId()).ifPresentOrElse(
                store -> {
                    String vendorId = store.getVendor().getId();
                    payloadBuilder.storeName(store.getName()).vendorId(vendorId);
                    OrderSocketPayload payload = payloadBuilder.build();

                    // Push to admin (all orders)
                    webSocketService.broadcastToAdmin(payload);

                    // Push to vendor-specific channel (only their store's orders)
                    webSocketService.broadcastToVendor(vendorId, payload);
                },
                () -> {
                    // restaurantId didn't match a store — still push to admin
                    webSocketService.broadcastToAdmin(payloadBuilder.build());
                    log.debug("restaurantId={} not found in stores table — skipping vendor broadcast",
                            event.getRestaurantId());
                }
        );
    }
}
