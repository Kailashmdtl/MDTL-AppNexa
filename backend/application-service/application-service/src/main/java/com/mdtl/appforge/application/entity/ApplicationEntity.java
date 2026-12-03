package com.mdtl.appforge.application.entity;

import com.mdtl.appforge.application.constants.AppEnvironment;
import com.mdtl.appforge.application.constants.ApplicationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "applications")
@Getter
@Setter
@NoArgsConstructor
public class ApplicationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 150)
    private String slug;

    @Column(length = 1000)
    private String description;

    @Column(length = 100)
    private String icon;

    @Column(name = "theme_color", length = 20)
    private String themeColor;

    @Column(name = "owner_id", length = 64)
    private String ownerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.DRAFT;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @Column(nullable = false, length = 50)
    private String category = "Custom";

    @Column(name = "target_users", length = 200)
    private String targetUsers;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppEnvironment environment = AppEnvironment.DEVELOPMENT;

    @Column(nullable = false, length = 100)
    private String folder = "My applications";

    @Column(length = 150)
    private String brand;

    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String requirements;

    @Column(length = 100)
    private String template;

    @Column(name = "published_at")
    private Instant publishedAt;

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
