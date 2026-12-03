package com.mdtl.appforge.datasource.entity;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "datasource_datasources")
@Getter
@Setter
@NoArgsConstructor
public class DatasourceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DatasourceType type;

    @Column(length = 255)
    private String host;

    private Integer port;

    @Column(name = "database_name", length = 255)
    private String databaseName;

    @Column(length = 150)
    private String username;

    @Column(name = "extra_params", length = 1000)
    private String extraParams;

    @Column(name = "base_url", length = 1000)
    private String baseUrl;

    @Column(name = "headers_json", length = 4000)
    private String headersJson;

    /** REST only: header that carries the secret (API key), e.g. "Authorization" or "X-Api-Key". */
    @Column(name = "secret_header", length = 100)
    private String secretHeader;

    /** AES-GCM encrypted password / API key (base64 of iv + ciphertext). Never returned to clients. */
    @Column(name = "secret_encrypted", length = 4000)
    private String secretEncrypted;

    @Column(name = "read_only", nullable = false)
    private boolean readOnly;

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
