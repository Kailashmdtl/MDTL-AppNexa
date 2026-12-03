package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.client.IntegrationServiceClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.LinkedHashMap;
import java.util.Map;

/** Sends order.paid to integration-service only after the order is committed; failures never reach the caller. */
@Component
public class OrderEventListener {

    private final IntegrationServiceClient integration;

    public OrderEventListener(IntegrationServiceClient integration) {
        this.integration = integration;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderPaid(OrderPaidEvent e) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", e.orderId());
        payload.put("orderNumber", e.orderNumber());
        payload.put("total", e.total());
        payload.put("currency", e.currency());
        payload.put("customerEmail", e.customerEmail());
        integration.publish(e.tenantId(), e.applicationId(), "order.paid", payload);
    }
}
