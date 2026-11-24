package com.foodorder.notification.service;

import com.foodorder.order.model.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Simulates push/SMS/email notifications.
 * In production, this would call an external notification gateway (FCM, Twilio, SES, etc.).
 * For now it logs clearly so you can see the full event flow in the console.
 */
@Slf4j
@Service
public class NotificationService {

    public void notifyOrderPlaced(OrderEvent event) {
        log.info("""
                [NOTIFICATION] ORDER PLACED
                  Customer   : {}
                  Order ID   : {}
                  Restaurant : {}
                  Items      : {}
                  Total      : ${}\
                """,
                event.getCustomerId(),
                event.getOrderId(),
                event.getRestaurantId(),
                event.getItems(),
                event.getTotalAmount());
    }

    public void notifyStatusUpdate(OrderEvent event) {
        String message = switch (event.getStatus()) {
            case ACCEPTED  -> "Your order has been accepted by the restaurant!";
            case PREPARING -> "The kitchen is now preparing your order.";
            case DELIVERED -> "Your order has been delivered. Enjoy your meal!";
            default        -> "Order status updated: " + event.getStatus();
        };

        log.info("[NOTIFICATION] STATUS UPDATE | orderId={} | customer={} | message={}",
                event.getOrderId(), event.getCustomerId(), message);
    }

    public void notifyDeadLetterEvent(String originalTopic, String rawPayload, String exceptionMessage) {
        log.error("""
                [NOTIFICATION] DEAD LETTER EVENT
                  Original Topic : {}
                  Exception      : {}
                  Raw Payload    : {}\
                """,
                originalTopic, exceptionMessage, rawPayload);
        // TODO: in production — alert on-call, open a support ticket, send to error monitoring (Sentry, etc.)
    }
}
