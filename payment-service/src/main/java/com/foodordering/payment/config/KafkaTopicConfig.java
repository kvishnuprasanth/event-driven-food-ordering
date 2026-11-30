package com.foodordering.payment.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.time.Duration;

@Configuration
public class KafkaTopicConfig {

    private static final String RETENTION = Long.toString(Duration.ofDays(30).toMillis());

    /** Journal of every payment state change, keyed by paymentKey (ordered per payment). */
    @Bean
    NewTopic paymentKeysTopic(PaymentProperties props) {
        return topic(props.topics().paymentKeys(), props);
    }

    /** Domain events for other services, keyed by orderId (ordered per order). */
    @Bean
    NewTopic paymentEventsTopic(PaymentProperties props) {
        return topic(props.topics().paymentEvents(), props);
    }

    private static NewTopic topic(String name, PaymentProperties props) {
        int replicas = props.topics().replicationFactor();
        return TopicBuilder.name(name)
                .partitions(6)
                .replicas(replicas)
                .config("retention.ms", RETENTION)
                // With RF=3 a write needs 2 replicas, so one broker can die without losing acked data
                .config("min.insync.replicas", Integer.toString(Math.min(2, replicas)))
                .build();
    }
}
