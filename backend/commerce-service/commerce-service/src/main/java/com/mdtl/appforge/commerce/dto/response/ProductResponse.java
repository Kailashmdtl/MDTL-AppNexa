package com.mdtl.appforge.commerce.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductResponse(
        Long id,
        Long applicationId,
        String name,
        String slug,
        String description,
        List<String> images,
        BigDecimal price,
        BigDecimal compareAtPrice,
        String currency,
        String sku,
        boolean trackInventory,
        int stock,
        boolean inStock,
        String status,
        List<Long> categoryIds,
        List<Option> options,
        List<Variant> variants,
        Instant createdAt,
        Instant updatedAt,
        Long version) {

    public record Option(String name, List<String> values) {
    }

    public record Variant(Long id, String sku, Map<String, String> optionValues, BigDecimal price, int stock) {
    }
}
