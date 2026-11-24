package com.foodorder.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record ProductRequest(
        @NotBlank String name,
        String description,
        @Positive double price,
        Boolean available
) {}
