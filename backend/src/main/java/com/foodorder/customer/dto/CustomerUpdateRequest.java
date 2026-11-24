package com.foodorder.customer.dto;

public record CustomerUpdateRequest(
        String fullName,
        String phone,
        String address
) {}
