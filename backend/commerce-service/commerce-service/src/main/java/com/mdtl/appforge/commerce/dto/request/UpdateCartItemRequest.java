package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** quantity 0 removes the line. */
public record UpdateCartItemRequest(@NotNull @Min(0) @Max(999) Integer quantity) {
}
