package com.foodorder.order.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderEvent {

    private String orderId;
    private String customerId;
    private String restaurantId;
    private List<String> items;
    private double totalAmount;
    private OrderStatus status;
    private Instant eventTimestamp;

    /**
     * Factory method — called by OrderController when a new order comes in via REST.
     * Assigns a UUID, sets status to PLACED, and stamps the current time.
     */
    public static OrderEvent newPlacedOrder(String customerId,
                                            String restaurantId,
                                            List<String> items,
                                            double totalAmount) {
        return OrderEvent.builder()
                .orderId(UUID.randomUUID().toString())
                .customerId(customerId)
                .restaurantId(restaurantId)
                .items(items)
                .totalAmount(totalAmount)
                .status(OrderStatus.PLACED)
                .eventTimestamp(Instant.now())
                .build();
    }
}
