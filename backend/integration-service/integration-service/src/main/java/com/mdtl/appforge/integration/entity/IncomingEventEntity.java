package com.mdtl.appforge.integration.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "integration_incoming_events")
@Getter
@Setter
@NoArgsConstructor
public class IncomingEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "hook_id", nullable = false)
    private Long hookId;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "content_type", length = 200)
    private String contentType;

    @Column
    private String payload;

    @Column(name = "source_ip", length = 64)
    private String sourceIp;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @PrePersist
    void onCreate() {
        receivedAt = Instant.now();
    }
}
