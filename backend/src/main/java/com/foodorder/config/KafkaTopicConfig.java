package com.foodorder.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Declares all Kafka topics as Spring beans.
 * Spring Boot auto-creates these via KafkaAdmin on startup,
 * so partitions and replication factor are set correctly even before first message.
 */
@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.order-events}")
    private String orderEventsTopic;

    @Value("${app.kafka.topics.order-status}")
    private String orderStatusTopic;

    @Value("${app.kafka.topics.order-events-dlt}")
    private String orderEventsDlt;

    @Value("${app.kafka.topics.order-status-dlt}")
    private String orderStatusDlt;

    // 3 partitions: keyed by restaurantId, so each partition = set of restaurants
    @Bean
    public NewTopic orderEventsTopic() {
        return TopicBuilder.name(orderEventsTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    // 3 partitions: keyed by orderId
    @Bean
    public NewTopic orderStatusTopic() {
        return TopicBuilder.name(orderStatusTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    // DLTs only need 1 partition — low volume, just for error inspection
    @Bean
    public NewTopic orderEventsDlt() {
        return TopicBuilder.name(orderEventsDlt)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderStatusDlt() {
        return TopicBuilder.name(orderStatusDlt)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
