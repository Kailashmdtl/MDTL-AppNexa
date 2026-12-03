package com.mdtl.appforge.commerce.service.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/** Always succeeds with a fake reference "TEST-...". No money moves. */
@Component
public class TestPaymentProvider implements PaymentProvider {

    public static final String METHOD = "TEST";

    @Override
    public String method() {
        return METHOD;
    }

    @Override
    public PaymentResult charge(String orderNumber, BigDecimal amount, String currency) {
        String ref = "TEST-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        return new PaymentResult(true, ref, "Test payment approved");
    }
}
