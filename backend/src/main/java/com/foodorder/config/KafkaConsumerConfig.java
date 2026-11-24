package com.foodorder.config;

import com.foodorder.order.model.OrderEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

/**
 * Two separate listener container factories — one per consumer group.
 *
 * Why separate factories?
 * - Each group gets its OWN offset tracking in Kafka (independent reads)
 * - Each group can have different retry/backoff policies
 * - kitchen-group: 3 retries × 2s — kitchen ops are more critical
 * - notification-group: 2 retries × 1s — notifications are best-effort
 *
 * Both use DeadLetterPublishingRecoverer: after exhausting retries,
 * Spring automatically routes the failed message to <topic>.DLT
 */
@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    private Map<String, Object> baseConsumerProps(String groupId) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.foodorder.*");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderEvent.class.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return props;
    }

    // ── kitchen-group ─────────────────────────────────────────────────────────

    @Bean
    public ConsumerFactory<String, OrderEvent> kitchenConsumerFactory() {
        return new DefaultKafkaConsumerFactory<>(baseConsumerProps("kitchen-group"));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderEvent>
    kitchenKafkaListenerContainerFactory(KafkaTemplate<String, OrderEvent> kafkaTemplate) {

        var factory = new ConcurrentKafkaListenerContainerFactory<String, OrderEvent>();
        factory.setConsumerFactory(kitchenConsumerFactory());
        factory.setConcurrency(3); // one thread per partition
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        // 3 attempts, 2 seconds apart, then send to DLT
        var errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(2000L, 3));
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    // ── notification-group ────────────────────────────────────────────────────

    @Bean
    public ConsumerFactory<String, OrderEvent> notificationConsumerFactory() {
        return new DefaultKafkaConsumerFactory<>(baseConsumerProps("notification-group"));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderEvent>
    notificationKafkaListenerContainerFactory(KafkaTemplate<String, OrderEvent> kafkaTemplate) {

        var factory = new ConcurrentKafkaListenerContainerFactory<String, OrderEvent>();
        factory.setConsumerFactory(notificationConsumerFactory());
        factory.setConcurrency(3);
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        // 2 attempts, 1 second apart — notifications are best-effort
        var errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2));
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }
}
