package com.mdtl.appforge.designer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Website settings of one application (theme, header/footer trees, menus, SEO defaults, domain). */
@Entity
@Table(name = "designer_sites")
@Getter
@Setter
@NoArgsConstructor
public class SiteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "site_name", nullable = false, length = 150)
    private String siteName;

    @Column(name = "theme")
    private String themeJson;

    @Column(name = "header")
    private String headerJson;

    @Column(name = "footer")
    private String footerJson;

    @Column(name = "menus")
    private String menusJson;

    @Column(name = "favicon_url", length = 1000)
    private String faviconUrl;

    @Column(name = "logo_url", length = 1000)
    private String logoUrl;

    @Column(name = "seo_defaults")
    private String seoDefaultsJson;

    @Column(name = "custom_domain", length = 255)
    private String customDomain;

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
