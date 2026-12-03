package com.mdtl.appforge.commerce.service.payment;

import java.math.BigDecimal;

/**
 * Takes payment for an order. Implementations never receive or store card data: a real provider would redirect to
 * or tokenize at the payment gateway. Only TEST exists today.
 */
public interface PaymentProvider {

    /** Payment method code accepted in the checkout request, e.g. "TEST". */
    String method();

    PaymentResult charge(String orderNumber, BigDecimal amount, String currency);

    record PaymentResult(boolean success, String reference, String message) {
    }
}
