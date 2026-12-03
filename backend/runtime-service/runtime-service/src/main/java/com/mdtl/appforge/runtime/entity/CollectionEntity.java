package com.mdtl.appforge.runtime.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** CMS collection schema of an app: fields and read/write permissions. Records live in runtime_records. */
@Entity
@Table(name = "runtime_collections")
@Getter
@Setter
@NoArgsConstructor
public class CollectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
    private String tenantId;

    @Column(name = "app_id", nullable = false, updatable = false)
    private Long appId;

    @Column(name = "collection_key", nullable = false, length = 100, updatable = false)
    private String key;

    @Column(nullable = false, length = 150)
    private String name;

    /** JSON array [{key,label,type,required,unique}]. */
    @Column(name = "fields", nullable = false, columnDefinition = "NVARCHAR(MAX)")
    private String fieldsJson;

    /** JSON {read, write}. */
    @Column(name = "permissions", nullable = false, columnDefinition = "NVARCHAR(MAX)")
    private String permissionsJson;

    @Column(name = "slug_field", length = 100)
    private String slugField;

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
