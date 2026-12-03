package com.mdtl.appforge.integration.entity;

import com.mdtl.appforge.integration.constants.AuthType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** External REST API registered for an application; the credential is stored AES-GCM encrypted. */
@Entity
@Table(name = "integration_connectors")
@Getter
@Setter
@NoArgsConstructor
public class ConnectorEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "application_id")
    private Long applicationId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "base_url", nullable = false, length = 2000)
    private String baseUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_type", nullable = false, length = 20)
    private AuthType authType = AuthType.NONE;

    /** Header name for API_KEY (default X-API-Key). */
    @Column(name = "auth_header", length = 100)
    private String authHeader;

    /** User name for BASIC. */
    @Column(length = 200)
    private String username;

    @Column(name = "secret_enc", length = 2000)
    private String secretEnc;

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
