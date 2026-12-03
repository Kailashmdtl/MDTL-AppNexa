package com.mdtl.appforge.commerce.service;

import java.math.BigDecimal;

/** Raised inside the transaction that marks an order PAID; delivered after commit by OrderEventListener. */
public record OrderPaidEvent(String tenantId, Long applicationId, Long orderId, String orderNumber, BigDecimal total,
                             String currency, String customerEmail) {
}
