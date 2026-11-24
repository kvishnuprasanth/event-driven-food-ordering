package com.foodorder.order.service;

import com.foodorder.order.model.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderProducerService {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.kafka.topics.order-events}")
    private String orderEventsTopic;

    @Value("${app.kafka.topics.order-status}")
    private String orderStatusTopic;

    /**
     * Publishes a new order to the order-events topic.
     * Key = restaurantId: guarantees all orders for the same restaurant
     * land on the same partition, preserving order per restaurant.
     */
    public void publishOrderEvent(OrderEvent event) {
        CompletableFuture<SendResult<String, OrderEvent>> future =
                kafkaTemplate.send(orderEventsTopic, event.getRestaurantId(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish order event orderId={}: {}",
                        event.getOrderId(), ex.getMessage());
            } else {
                log.info("Published order-events | orderId={} | partition={} | offset={}",
                        event.getOrderId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }

    /**
     * Publishes a status update to the order-status topic.
     * Key = orderId: lets status consumers track one specific order via partition.
     * Used by KitchenService after persisting the order.
     */
    public void publishStatusEvent(OrderEvent event) {
        CompletableFuture<SendResult<String, OrderEvent>> future =
                kafkaTemplate.send(orderStatusTopic, event.getOrderId(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish status event orderId={} status={}: {}",
                        event.getOrderId(), event.getStatus(), ex.getMessage());
            } else {
                log.info("Published order-status | orderId={} | status={} | partition={} | offset={}",
                        event.getOrderId(),
                        event.getStatus(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
