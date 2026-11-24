package com.foodorder.analytics.controller;

import com.foodorder.analytics.consumer.AnalyticsConsumer;
import com.foodorder.analytics.dto.OrderAnalyticsResponse;
import com.foodorder.kitchen.repository.KitchenOrderRepository;
import com.foodorder.order.model.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Two-source analytics endpoint:
 *
 * 1. LIVE (in-memory) — from AnalyticsConsumer, a dedicated Kafka consumer group
 *    that counts events as they stream in. Zero DB reads. This is the Kafka-native
 *    pattern for real-time dashboards.
 *
 * 2. PERSISTED (H2) — from KitchenOrderRepository. These counts only reflect orders
 *    that kitchen-group has successfully processed and saved.
 *
 * Comparing the two is intentionally educational: if liveOrderCount > persistedTotalOrders,
 * it means some events are still in-flight through the kitchen pipeline.
 */
@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsConsumer analyticsConsumer;
    private final KitchenOrderRepository repository;

    @GetMapping("/orders")
    public ResponseEntity<OrderAnalyticsResponse> getOrderAnalytics() {
        // H2 revenue for the persisted section
        Map<String, Double> persistedRevenueMap = new HashMap<>();
        repository.revenueByRestaurant()
                  .forEach(row -> persistedRevenueMap.put((String) row[0], (Double) row[1]));

        OrderAnalyticsResponse response = OrderAnalyticsResponse.builder()
                // Live in-memory stats (analytics-group)
                .liveOrderCount(analyticsConsumer.getTotalOrderCount())
                .ordersPerRestaurant(analyticsConsumer.getOrdersPerRestaurant())
                .liveRevenuePerRestaurant(analyticsConsumer.getLiveRevenuePerRestaurant())
                // Persisted stats (H2 via kitchen-group)
                .persistedTotalOrders(repository.count())
                .acceptedCount(repository.countByStatus(OrderStatus.ACCEPTED))
                .preparingCount(repository.countByStatus(OrderStatus.PREPARING))
                .deliveredCount(repository.countByStatus(OrderStatus.DELIVERED))
                .persistedRevenueByRestaurant(persistedRevenueMap)
                .build();

        return ResponseEntity.ok(response);
    }
}
