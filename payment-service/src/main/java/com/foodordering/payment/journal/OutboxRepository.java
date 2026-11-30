package com.foodordering.payment.journal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    /**
     * Claims the oldest unpublished rows. SKIP LOCKED lets several service
     * instances relay in parallel without publishing the same row twice.
     */
    @Query(value = """
            SELECT * FROM outbox_events
            WHERE published_at IS NULL
            ORDER BY id
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvent> lockUnpublished(int limit);

    @Modifying
    @Query("UPDATE OutboxEvent e SET e.publishedAt = :at WHERE e.id IN :ids")
    void markPublished(List<Long> ids, Instant at);
}
