package com.foodorder.notification.consumer;

import com.foodorder.notification.service.NotificationService;
import com.foodorder.order.model.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Reads from order-status as notification-group.
 *
 * This topic carries ACCEPTED / PREPARING / DELIVERED events published by KitchenService.
 * Each status change triggers a contextual notification to the customer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderStatusNotificationConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
        topics           = "${app.kafka.topics.order-status}",
        groupId          = "notification-group",
        containerFactory = "notificationKafkaListenerContainerFactory"
    )
    public void onStatusUpdate(@Payload OrderEvent event) {
        log.info("[notification-group/order-status] orderId={} | status={}",
                event.getOrderId(), event.getStatus());
        notificationService.notifyStatusUpdate(event);
    }
}
