package com.foodorder.notification.consumer;

import com.foodorder.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * Catches messages that failed all retry attempts.
 *
 * How this works:
 * - KafkaConsumerConfig configures DeadLetterPublishingRecoverer for both container factories
 * - After exhausting retries, Spring Kafka automatically routes the message to <topic>.DLT
 * - Spring also adds useful headers: original topic, partition, offset, and exception details
 *
 * Try it: send a malformed JSON to order-events via Kafka UI.
 * After 3 retry attempts (6 seconds), it will appear here.
 *
 * Uses raw byte[] as value type — avoids deserialization failure on the DLT itself
 * (the original message may have caused a deserialization error).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeadLetterConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
        topics = {
            "${app.kafka.topics.order-events-dlt}",
            "${app.kafka.topics.order-status-dlt}"
        },
        groupId = "dlt-handler-group"
    )
    public void onDeadLetter(
            ConsumerRecord<String, byte[]> record,
            @Header(name = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String exceptionMessage,
            @Header(name = KafkaHeaders.DLT_ORIGINAL_TOPIC, required = false) String originalTopic) {

        String rawPayload = record.value() != null ? new String(record.value()) : "[null payload]";
        String topic = originalTopic != null ? originalTopic : record.topic();
        String exception = exceptionMessage != null ? exceptionMessage : "unknown";

        log.error("[DLT] Dead letter received | originalTopic={} | key={} | exception={}",
                topic, record.key(), exception);

        notificationService.notifyDeadLetterEvent(topic, rawPayload, exception);
    }
}
