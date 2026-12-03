package com.mdtl.appforge.datasource.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "datasource_queries")
@Getter
@Setter
@NoArgsConstructor
public class QueryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "datasource_id", nullable = false)
    private Long datasourceId;

    /** Id of the application in application-service (no cross-service join). */
    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "sql_text", length = 4000)
    private String sqlText;

    @Column(name = "rest_method", length = 10)
    private String restMethod;

    @Column(name = "rest_path", length = 2000)
    private String restPath;

    @Column(name = "rest_headers_json", length = 4000)
    private String restHeadersJson;

    @Column(name = "rest_body", length = 4000)
    private String restBody;

    @Column(name = "parameters_json", length = 4000)
    private String parametersJson;

    @Column(name = "run_on_page_load", nullable = false)
    private boolean runOnPageLoad;

    @Column(name = "timeout_seconds", nullable = false)
    private int timeoutSeconds = 30;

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
