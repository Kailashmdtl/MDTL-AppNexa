package com.mdtl.appforge.designer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "designer_pages")
@Getter
@Setter
@NoArgsConstructor
public class PageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 150)
    private String slug;

    @Column(name = "route_path", nullable = false, length = 300)
    private String routePath;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "is_home", nullable = false)
    private boolean home;

    /** Component tree: {id,type,props,styles,events,children[]}. */
    @Column(name = "layout_json", nullable = false)
    private String layoutJson;

    /** Free CSS text for the page. */
    @Column(name = "styles")
    private String styles;

    @Column(name = "settings_json")
    private String settingsJson;

    /** Page SEO JSON {title, description, ogImage, canonical, noIndex}. */
    @Column(name = "seo")
    private String seoJson;

    /** STATIC | DYNAMIC_ITEM | DYNAMIC_LIST. */
    @Column(name = "page_type", nullable = false, length = 20)
    private String pageType = "STATIC";

    @Column(name = "collection_key", length = 100)
    private String collectionKey;

    /** URL pattern for dynamic pages, e.g. /blog/{slug}. */
    @Column(name = "url_pattern", length = 300)
    private String urlPattern;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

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
