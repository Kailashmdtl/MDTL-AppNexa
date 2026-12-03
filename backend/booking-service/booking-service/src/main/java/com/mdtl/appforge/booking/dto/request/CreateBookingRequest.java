package com.mdtl.appforge.booking.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Public booking. staffId optional: the first free staff member of the service is assigned. */
public record CreateBookingRequest(
        @NotBlank @Size(max = 150) String serviceSlug,
        Long staffId,
        @NotNull Instant start,
        @NotNull @Valid Customer customer,
        @Size(max = 2000) String notes) {

    public record Customer(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @Size(max = 40) String phone) {
    }
}
