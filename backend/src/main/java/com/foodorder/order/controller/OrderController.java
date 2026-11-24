package com.foodorder.order.controller;

import com.foodorder.order.model.OrderEvent;
import com.foodorder.order.service.OrderProducerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderProducerService producerService;

    /**
     * Place a new food order.
     * Immediately returns HTTP 202 Accepted — the order is published to Kafka
     * and kitchen/notification services will process it asynchronously.
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> placeOrder(@Valid @RequestBody OrderRequest request) {
        OrderEvent event = OrderEvent.newPlacedOrder(
                request.customerId(),
                request.restaurantId(),
                request.items(),
                request.totalAmount()
        );

        producerService.publishOrderEvent(event);

        log.info("Order accepted | orderId={} | customer={} | restaurant={}",
                event.getOrderId(), event.getCustomerId(), event.getRestaurantId());

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(Map.of(
                        "orderId", event.getOrderId(),
                        "status", event.getStatus().name(),
                        "message", "Order received and is being processed"
                ));
    }

    /**
     * Immutable request DTO using Java record.
     * Validation annotations ensure the controller rejects bad requests
     * before they reach Kafka.
     */
    public record OrderRequest(
            @NotBlank(message = "customerId is required") String customerId,
            @NotBlank(message = "restaurantId is required") String restaurantId,
            @NotEmpty(message = "At least one item is required") List<String> items,
            @Positive(message = "totalAmount must be positive") double totalAmount
    ) {}
}
