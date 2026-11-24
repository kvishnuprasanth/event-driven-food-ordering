package com.foodorder.product.dto;

public record ProductResponse(
        String id,
        String name,
        String description,
        double price,
        boolean available,
        String storeId,
        String storeName
) {}
