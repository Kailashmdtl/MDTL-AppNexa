package com.mdtl.appforge.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One HTTP attempt of a webhook delivery; all attempts of one delivery share deliveryId. */
@Entity
@Table(name = "integration_webhook_deliveries")
@Getter
@Setter
@NoArgsConstructor
public class WebhookDeliveryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "webhook_id", nullable = false)
    private Long webhookId;

    @Column(name = "delivery_id", nullable = false, length = 36)
    private String deliveryId;

    @Column(nullable = false, length = 150)
    private String event;

    @Column(nullable = false)
    private int attempt;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(length = 1000)
    private String error;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
