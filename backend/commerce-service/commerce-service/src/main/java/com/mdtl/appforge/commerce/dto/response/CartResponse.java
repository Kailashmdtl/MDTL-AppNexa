package com.mdtl.appforge.commerce.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Cart with server-computed prices. couponMessage explains why an applied coupon currently gives no discount
 * (expired, below minimum order, ...); null when the coupon applies or none is set.
 * A line is "available" when the product is still ACTIVE and in stock for the quantity.
 */
public record CartResponse(
        Long cartId,
        String status,
        String currency,
        List<Line> lines,
        int itemCount,
        String couponCode,
        String couponMessage,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal tax,
        BigDecimal shipping,
        BigDecimal total) {

    public record Line(Long itemId, Long productId, Long variantId, String name, String slug, String sku,
                       String image, Map<String, String> optionValues, BigDecimal unitPrice, int quantity,
                       BigDecimal lineTotal, boolean available) {
    }
}
