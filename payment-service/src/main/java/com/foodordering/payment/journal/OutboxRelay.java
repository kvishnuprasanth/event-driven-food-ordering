package com.foodordering.payment.journal;

import com.foodordering.payment.config.PaymentProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Publishes outbox rows to Kafka and marks them published only after the broker
 * acknowledges them (acks=all, idempotent producer). A crash between send and
 * mark means the row is sent again — consumers dedupe on {@code eventId}.
 */
@Slf4j
@Component
public class OutboxRelay {

    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate tx;
    private final PaymentProperties props;
    private final TaskExecutor executor;

    public OutboxRelay(OutboxRepository outbox, KafkaTemplate<String, String> kafka,
                       PlatformTransactionManager txManager, PaymentProperties props,
                       @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.props = props;
        this.executor = executor;
        // Own transaction: publishNow runs from an afterCommit callback of the caller's transaction
        this.tx = new TransactionTemplate(txManager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Scheduled(fixedDelayString = "${payment.outbox.poll-interval}")
    public void relayPending() {
        int published;
        do {
            published = relayBatch();
        } while (published == props.outbox().batchSize());
    }

    /**
     * Fast path right after a commit, so Kafka usually has the event within
     * milliseconds. Runs off the request thread: a slow or dead broker must
     * never hold up checkout, and the row is already safe in Postgres.
     */
    public void publishNow(List<Long> ids) {
        executor.execute(() -> {
            try {
                relayBatch();
            } catch (RuntimeException e) {
                log.warn("Immediate publish of outbox {} failed, scheduled relay will retry: {}", ids, e.getMessage());
            }
        });
    }

    private int relayBatch() {
        Integer count = tx.execute(status -> {
            List<OutboxEvent> batch = outbox.lockUnpublished(props.outbox().batchSize());
            List<Long> done = new ArrayList<>();
            for (OutboxEvent event : batch) {
                try {
                    kafka.send(event.getTopic(), event.getMessageKey(), event.getPayload())
                            .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    done.add(event.getId());
                } catch (Exception e) {
                    // Stop at the first failure to keep per-key ordering intact
                    log.warn("Kafka publish failed for outbox {}: {}", event.getId(), e.getMessage());
                    break;
                }
            }
            if (!done.isEmpty()) {
                outbox.markPublished(done, Instant.now());
            }
            return done.size();
        });
        return count == null ? 0 : count;
    }
}
