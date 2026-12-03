package com.mdtl.appforge.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Outgoing webhook. events = comma-separated event names ("*" = all); headersJson = JSON object. */
@Entity
@Table(name = "integration_webhooks")
@Getter
@Setter
@NoArgsConstructor
public class WebhookEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "target_url", nullable = false, length = 2000)
    private String targetUrl;

    @Column(nullable = false, length = 2000)
    private String events;

    @Column(name = "headers_json", length = 4000)
    private String headersJson;

    @Column(name = "secret_enc", length = 1000)
    private String secretEnc;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_by", length = 64)
    private String updatedBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
