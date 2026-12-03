package com.mdtl.appforge.designer.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Immutable snapshot of a page, written on every save. */
@Entity
@Table(name = "designer_page_versions")
@Getter
@Setter
@NoArgsConstructor
public class PageVersionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "page_id", nullable = false, updatable = false)
    private Long pageId;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @Column(name = "layout_json", nullable = false, updatable = false)
    private String layoutJson;

    @Column(name = "styles", updatable = false)
    private String styles;

    @Column(name = "settings_json", updatable = false)
    private String settingsJson;

    @Column(length = 500, updatable = false)
    private String comment;

    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
