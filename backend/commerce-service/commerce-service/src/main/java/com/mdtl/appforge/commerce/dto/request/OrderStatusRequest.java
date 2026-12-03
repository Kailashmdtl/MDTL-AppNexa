package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record OrderStatusRequest(
        @NotNull @Pattern(regexp = "^(PENDING|PAID|FULFILLED|DELIVERED|CANCELLED|REFUNDED)$",
                message = "PENDING, PAID, FULFILLED, DELIVERED, CANCELLED or REFUNDED") String status) {
}
