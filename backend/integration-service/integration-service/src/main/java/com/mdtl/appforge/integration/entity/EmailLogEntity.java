package com.mdtl.appforge.integration.entity;

import com.mdtl.appforge.integration.constants.EmailStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One send request. recipients = comma-separated addresses. The rendered body is not stored. */
@Entity
@Table(name = "integration_email_logs")
@Getter
@Setter
@NoArgsConstructor
public class EmailLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "template_id")
    private Long templateId;

    @Column(nullable = false, length = 4000)
    private String recipients;

    @Column(nullable = false, length = 500)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailStatus status = EmailStatus.PENDING;

    @Column(length = 1000)
    private String error;

    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
