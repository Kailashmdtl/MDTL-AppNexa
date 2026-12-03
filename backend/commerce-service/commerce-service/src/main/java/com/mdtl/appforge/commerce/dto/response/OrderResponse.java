package com.mdtl.appforge.commerce.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record OrderResponse(
        Long id,
        Long applicationId,
        String orderNumber,
        String status,
        Long memberId,
        Customer customer,
        Address shippingAddress,
        List<Item> lines,
        List<HistoryEntry> history,
        String currency,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal tax,
        BigDecimal shipping,
        BigDecimal total,
        String couponCode,
        String paymentMethod,
        String paymentReference,
        Instant paidAt,
        Instant createdAt,
        Instant updatedAt) {

    public record Customer(String name, String email, String phone) {
    }

    public record Address(String line1, String line2, String city, String state, String postalCode,
                          String country) {
    }

    public record Item(Long id, Long productId, Long variantId, String name, String sku, String image,
                       Map<String, String> optionValues, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    public record HistoryEntry(String status, java.time.Instant at, String note) {
    }
}
