package com.mdtl.appforge.commerce.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Create or replace a product. Missing slug is derived from the name; missing currency is the store currency;
 * missing status is DRAFT. Variants are matched by id: listed ids are updated, new entries (no id) are added and
 * variants left out are deleted.
 */
public record ProductRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 200) @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "lower-case letters, digits and single dashes") String slug,
        @Size(max = 20000) String description,
        @Size(max = 50) List<@NotBlank @Size(max = 2000) String> images,
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
        @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal compareAtPrice,
        @Pattern(regexp = "^[A-Z]{3}$", message = "ISO 4217 code, e.g. INR") String currency,
        @Size(max = 100) String sku,
        Boolean trackInventory,
        @Min(0) @Max(1_000_000_000) Integer stock,
        @Pattern(regexp = "^(DRAFT|ACTIVE|ARCHIVED)$", message = "DRAFT, ACTIVE or ARCHIVED") String status,
        @Size(max = 100) List<@NotNull Long> categoryIds,
        @Size(max = 10) List<@Valid OptionRequest> options,
        @Size(max = 500) List<@Valid VariantRequest> variants) {

    public record OptionRequest(
            @NotBlank @Size(max = 100) String name,
            @NotEmpty @Size(max = 100) List<@NotBlank @Size(max = 100) String> values) {
    }

    public record VariantRequest(
            Long id,
            @Size(max = 100) String sku,
            Map<String, String> optionValues,
            @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
            @Min(0) @Max(1_000_000_000) Integer stock) {
    }
}
