package com.foodorder.vendor.dto;

public record VendorResponse(
        String id,
        String email,
        String businessName,
        String phone,
        String address
) {}
