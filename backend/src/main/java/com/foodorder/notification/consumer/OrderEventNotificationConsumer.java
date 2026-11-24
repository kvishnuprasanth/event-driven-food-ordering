package com.foodorder.notification.consumer;

import com.foodorder.notification.service.NotificationService;
import com.foodorder.order.model.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Reads from order-events as notification-group.
 *
 * KEY CONCEPT: This listener and KitchenConsumer both read from order-events,
 * but they have different groupIds. Kafka delivers EVERY message to BOTH groups.
 * This is fan-out for free — one producer write, N consumer groups all get it.
 *
 * notification-group offset is tracked independently from kitchen-group.
 * If notifications fall behind during a traffic spike, kitchen processing is unaffected.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventNotificationConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
        topics           = "${app.kafka.topics.order-events}",
        groupId          = "notification-group",
        containerFactory = "notificationKafkaListenerContainerFactory"
    )
    public void onOrderPlaced(@Payload OrderEvent event) {
        log.info("[notification-group/order-events] orderId={}", event.getOrderId());
        notificationService.notifyOrderPlaced(event);
    }
}
