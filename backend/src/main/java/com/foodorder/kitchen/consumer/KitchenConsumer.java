package com.foodorder.kitchen.consumer;

import com.foodorder.kitchen.service.KitchenService;
import com.foodorder.order.model.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Listens to the order-events topic as kitchen-group.
 *
 * Key Kafka concept demonstrated here:
 * - groupId = "kitchen-group" gives this consumer its own offset pointer.
 *   Even if notification-group is miles behind, kitchen-group reads at its own pace.
 * - containerFactory = "kitchenKafkaListenerContainerFactory" links to the
 *   factory with kitchen-specific retry/DLT policy defined in KafkaConsumerConfig.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KitchenConsumer {

    private final KitchenService kitchenService;

    @KafkaListener(
        topics           = "${app.kafka.topics.order-events}",
        groupId          = "kitchen-group",
        containerFactory = "kitchenKafkaListenerContainerFactory"
    )
    public void onOrderEvent(
            @Payload OrderEvent event,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("[kitchen-group] Received | orderId={} | partition={} | offset={}",
                event.getOrderId(), partition, offset);

        kitchenService.processIncomingOrder(event);
    }
}
