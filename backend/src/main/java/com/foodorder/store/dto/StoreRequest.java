package com.foodorder.store.dto;

import jakarta.validation.constraints.NotBlank;

public record StoreRequest(
        @NotBlank String name,
        String address,
        String phone,
        @NotBlank String vendorId
) {}
