package com.foodorder.analytics.consumer;

import com.foodorder.order.model.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A dedicated consumer group that maintains live order counts per restaurant
 * purely in memory — no DB involved.
 *
 * This is the Kafka-native analytics pattern:
 * - analytics-group has its own offset pointer, completely independent of
 *   kitchen-group and notification-group
 * - Counts accumulate as long as the app is running; on restart they rebuild
 *   from Kafka's retained log (auto.offset.reset=earliest)
 * - ConcurrentHashMap + AtomicLong = lock-free thread safety across
 *   the 3 concurrent listener threads (one per partition)
 *
 * Real-world analogy: this is what Netflix does for their real-time
 * viewing counters — a separate consumer group reads the same stream
 * and aggregates without touching the main persistence layer.
 */
@Slf4j
@Component
public class AnalyticsConsumer {

    // restaurantId → total orders received (since app start / Kafka log beginning)
    private final ConcurrentHashMap<String, AtomicLong> ordersPerRestaurant = new ConcurrentHashMap<>();

    // restaurantId → total revenue
    private final ConcurrentHashMap<String, AtomicLong> revenuePerRestaurant = new ConcurrentHashMap<>();

    @KafkaListener(
        topics           = "${app.kafka.topics.order-events}",
        groupId          = "analytics-group",
        containerFactory = "notificationKafkaListenerContainerFactory"
    )
    public void onOrderEvent(@Payload OrderEvent event) {
        String restaurantId = event.getRestaurantId();

        // computeIfAbsent is atomic — safe under concurrent partition reads
        ordersPerRestaurant
                .computeIfAbsent(restaurantId, k -> new AtomicLong(0))
                .incrementAndGet();

        // Store revenue as paise/cents (long) to avoid floating-point drift
        // multiply totalAmount by 100 and store as long
        long amountInCents = Math.round(event.getTotalAmount() * 100);
        revenuePerRestaurant
                .computeIfAbsent(restaurantId, k -> new AtomicLong(0))
                .addAndGet(amountInCents);

        log.debug("[analytics-group] orderId={} | restaurant={} | running total={}",
                event.getOrderId(), restaurantId,
                ordersPerRestaurant.get(restaurantId).get());
    }

    /** Returns an unmodifiable snapshot of current order counts. */
    public Map<String, Long> getOrdersPerRestaurant() {
        Map<String, Long> snapshot = new ConcurrentHashMap<>();
        ordersPerRestaurant.forEach((k, v) -> snapshot.put(k, v.get()));
        return Collections.unmodifiableMap(snapshot);
    }

    /** Returns revenue per restaurant in original currency units (divided back from cents). */
    public Map<String, Double> getLiveRevenuePerRestaurant() {
        Map<String, Double> snapshot = new ConcurrentHashMap<>();
        revenuePerRestaurant.forEach((k, v) -> snapshot.put(k, v.get() / 100.0));
        return Collections.unmodifiableMap(snapshot);
    }

    public long getTotalOrderCount() {
        return ordersPerRestaurant.values().stream().mapToLong(AtomicLong::get).sum();
    }
}
