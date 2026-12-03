package com.mdtl.appforge.integration.dto.response;

import java.time.Instant;

public record WebhookDeliveryResponse(
        Long id,
        Long webhookId,
        String deliveryId,
        String event,
        int attempt,
        Integer statusCode,
        boolean success,
        long durationMs,
        String error,
        Instant createdAt) {
}
