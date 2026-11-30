package com.foodordering.payment.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.payment.config.PaymentProperties;
import com.foodordering.payment.journal.PaymentSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * If Redis comes back empty (flushed, new instance, lost volume), replay the
 * Kafka payment-keys journal from the beginning and restore every payment that
 * is still in flight. Postgres stays authoritative; this just warms the fast path.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisRebuilder {

    private static final Duration POLL = Duration.ofMillis(500);

    private final PaymentKeyCache cache;
    private final KafkaProperties kafkaProperties;
    private final PaymentProperties props;
    private final ObjectMapper mapper;

    @EventListener(ApplicationReadyEvent.class)
    public void rebuildIfEmpty() {
        try {
            if (!cache.needsRebuild()) {
                return;
            }
            Map<String, PaymentSnapshot> latest = replayJournal();
            latest.values().stream()
                    .filter(s -> s.status().isInFlight())
                    .forEach(cache::put);
            cache.markRebuilt(Instant.now().toString());
            log.info("Redis rebuilt from Kafka: {} keys replayed, {} in flight",
                    latest.size(), cache.inFlightCount());
        } catch (RuntimeException e) {
            log.warn("Redis rebuild skipped ({}); recovery job still reads Postgres", e.getMessage());
        }
    }

    private Map<String, PaymentSnapshot> replayJournal() {
        Map<String, Object> config = new HashMap<>(kafkaProperties.buildConsumerProperties(null));
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        Map<String, PaymentSnapshot> latest = new HashMap<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(config)) {
            List<TopicPartition> partitions = consumer.partitionsFor(props.topics().paymentKeys()).stream()
                    .map(p -> new TopicPartition(p.topic(), p.partition()))
                    .toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            Map<TopicPartition, Long> end = consumer.endOffsets(partitions);

            while (partitions.stream().anyMatch(tp -> consumer.position(tp) < end.get(tp))) {
                for (ConsumerRecord<String, String> record : consumer.poll(POLL)) {
                    PaymentSnapshot s = parse(record.value());
                    // Records are ordered per key (one partition per paymentKey), so last write wins
                    latest.put(s.paymentKey(), s);
                }
            }
        }
        return latest;
    }

    private PaymentSnapshot parse(String json) {
        try {
            return mapper.readValue(json, PaymentSnapshot.class);
        } catch (Exception e) {
            throw new IllegalStateException("Corrupt journal record", e);
        }
    }
}
