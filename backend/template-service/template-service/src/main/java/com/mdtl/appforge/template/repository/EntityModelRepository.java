package com.mdtl.appforge.template.repository;

import com.mdtl.appforge.template.entity.EntityModelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EntityModelRepository extends JpaRepository<EntityModelEntity, Long> {

    Optional<EntityModelEntity> findByIdAndTenantId(Long id, String tenantId);

    List<EntityModelEntity> findByTenantIdAndApplicationIdOrderByNameAsc(String tenantId, Long applicationId);

    boolean existsByTenantIdAndApplicationIdAndNameIgnoreCase(String tenantId, Long applicationId, String name);

    boolean existsByTenantIdAndApplicationIdAndNameIgnoreCaseAndIdNot(String tenantId, Long applicationId, String name,
                                                                      Long id);

    boolean existsByTenantIdAndApplicationIdAndTableNameIgnoreCase(String tenantId, Long applicationId,
                                                                   String tableName);

    boolean existsByTenantIdAndApplicationIdAndTableNameIgnoreCaseAndIdNot(String tenantId, Long applicationId,
                                                                           String tableName, Long id);
}
