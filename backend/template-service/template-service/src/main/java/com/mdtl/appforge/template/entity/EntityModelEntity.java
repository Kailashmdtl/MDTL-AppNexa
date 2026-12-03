package com.mdtl.appforge.template.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** An entity designed for an application (JHipster-like). Fields and relations are JSON arrays. */
@Entity
@Table(name = "template_entity_models")
@Getter
@Setter
@NoArgsConstructor
public class EntityModelEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(name = "table_name", nullable = false, length = 128)
    private String tableName;

    @Column(length = 1000)
    private String description;

    @Column(name = "fields_json", nullable = false)
    private String fieldsJson = "[]";

    @Column(name = "relations_json", nullable = false)
    private String relationsJson = "[]";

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
