package com.foodorder.vendor.dto;

public record VendorUpdateRequest(
        String businessName,
        String phone,
        String address
) {}
