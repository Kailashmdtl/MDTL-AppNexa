package com.mdtl.appforge.reporting.repository;

import com.mdtl.appforge.reporting.entity.AuditLogEntity;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long>,
        JpaSpecificationExecutor<AuditLogEntity> {

    /** Builds a filter; every null argument is ignored. */
    static Specification<AuditLogEntity> filter(String tenantId, String actor, String action, String entityType,
                                                String entityId, Instant from, Instant to) {
        return (root, query, cb) -> {
            var p = cb.conjunction();
            p = cb.and(p, cb.equal(root.get("tenantId"), tenantId));
            if (actor != null) {
                p = cb.and(p, cb.equal(root.get("actor"), actor));
            }
            if (action != null) {
                p = cb.and(p, cb.equal(root.get("action"), action));
            }
            if (entityType != null) {
                p = cb.and(p, cb.equal(root.get("entityType"), entityType));
            }
            if (entityId != null) {
                p = cb.and(p, cb.equal(root.get("entityId"), entityId));
            }
            if (from != null) {
                p = cb.and(p, cb.greaterThanOrEqualTo(root.<Instant>get("occurredAt"), from));
            }
            if (to != null) {
                p = cb.and(p, cb.lessThan(root.<Instant>get("occurredAt"), to));
            }
            return p;
        };
    }
}
