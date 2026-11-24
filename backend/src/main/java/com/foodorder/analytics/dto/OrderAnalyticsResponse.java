package com.foodorder.analytics.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class OrderAnalyticsResponse {
    // ── Live counts from in-memory Kafka consumer (analytics-group) ───────────
    private long liveOrderCount;                          // total events seen since app start
    private Map<String, Long> ordersPerRestaurant;        // per-restaurant breakdown
    private Map<String, Double> liveRevenuePerRestaurant; // revenue tracked in-memory

    // ── Persisted counts from H2 (kitchen-group writes these) ────────────────
    private long persistedTotalOrders;
    private long acceptedCount;
    private long preparingCount;
    private long deliveredCount;
    private Map<String, Double> persistedRevenueByRestaurant;
}
