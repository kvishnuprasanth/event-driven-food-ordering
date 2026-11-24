package com.foodorder.store.dto;

public record StoreResponse(
        String id,
        String name,
        String address,
        String phone,
        String vendorId,
        String vendorBusinessName
) {}
