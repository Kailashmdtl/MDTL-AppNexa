package com.mdtl.appforge.commerce.dto.response;

import java.math.BigDecimal;

public record CheckoutResponse(Long orderId, String orderNumber, String status, BigDecimal total, String currency,
                               String paymentReference) {
}
