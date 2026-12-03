package com.mdtl.appforge.runtime.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A visitor account of a published site (separate from AppForge platform users). */
@Entity
@Table(name = "runtime_site_members")
@Getter
@Setter
@NoArgsConstructor
public class SiteMemberEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
    private String tenantId;

    @Column(name = "app_id", nullable = false, updatable = false)
    private Long appId;

    @Column(nullable = false, length = 254, updatable = false)
    private String email;

    /** BCrypt hash; never exposed. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "display_name", length = 150)
    private String displayName;

    /** PENDING | ACTIVE | BLOCKED. */
    @Column(nullable = false, length = 20)
    private String status;

    /** JSON array of role names. */
    @Column(name = "roles", columnDefinition = "NVARCHAR(MAX)")
    private String rolesJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private long rowVersion;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
