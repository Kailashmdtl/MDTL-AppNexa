package com.mdtl.appforge.booking.dto.request;

import com.mdtl.appforge.booking.constants.LocationType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Create / replace a service. slug defaults to a slug of name; capacity 1 = appointment, &gt; 1 = class. */
public record ServiceRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 150) @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "lowercase letters, digits and dashes")
        String slug,
        @Size(max = 4000) String description,
        @NotNull @Min(5) @Max(1440) Integer durationMinutes,
        @Min(0) @Max(1440) Integer bufferMinutes,
        @DecimalMin("0.00") BigDecimal price,
        @Pattern(regexp = "^[A-Z]{3}$", message = "ISO 4217 code, e.g. INR") String currency,
        @Min(1) @Max(1000) Integer capacity,
        List<Long> staffIds,
        Boolean active,
        LocationType locationType,
        @Size(max = 500) String location) {
}
