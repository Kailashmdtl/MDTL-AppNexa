package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Adds to the quantity when the same product/variant is already in the cart. */
public record AddCartItemRequest(
        @NotNull Long productId,
        Long variantId,
        @NotNull @Min(1) @Max(999) Integer quantity) {
}
