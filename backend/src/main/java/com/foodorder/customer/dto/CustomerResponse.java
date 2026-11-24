package com.foodorder.customer.dto;

public record CustomerResponse(
        String id,
        String email,
        String fullName,
        String phone,
        String address
) {}
