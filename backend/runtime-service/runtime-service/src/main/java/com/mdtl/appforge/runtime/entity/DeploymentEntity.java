package com.mdtl.appforge.runtime.entity;

import com.mdtl.appforge.runtime.constants.DeploymentEnvironment;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Immutable snapshot of a published app; only the active flag changes (activate / rollback). */
@Entity
@Table(name = "runtime_deployments")
@Getter
@Setter
@NoArgsConstructor
public class DeploymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
    private String tenantId;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(name = "app_slug", nullable = false, length = 150, updatable = false)
    private String appSlug;

    @Column(nullable = false, updatable = false)
    private int version;

    @Column(name = "app_version", updatable = false)
    private Integer appVersion;

    @Column(nullable = false, updatable = false, columnDefinition = "NVARCHAR(MAX)")
    private String snapshot;

    @Column(nullable = false)
    private boolean active;

    @Column(length = 150, updatable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private DeploymentEnvironment environment = DeploymentEnvironment.DEVELOPMENT;

    @Column(length = 2000, updatable = false)
    private String notes;

    @Column(name = "deployed_by", length = 64, updatable = false)
    private String deployedBy;

    @Column(name = "deployed_at", nullable = false, updatable = false)
    private Instant deployedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    @PrePersist
    void onCreate() {
        deployedAt = Instant.now();
    }
}
