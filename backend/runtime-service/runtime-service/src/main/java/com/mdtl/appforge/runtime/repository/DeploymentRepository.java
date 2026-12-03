package com.mdtl.appforge.runtime.repository;

import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DeploymentRepository extends JpaRepository<DeploymentEntity, Long> {

    Optional<DeploymentEntity> findByIdAndTenantIdAndApplicationId(Long id, String tenantId, Long applicationId);

    Optional<DeploymentEntity> findFirstByTenantIdAndAppSlugAndActiveTrueOrderByVersionDesc(String tenantId,
                                                                                            String appSlug);

    Optional<DeploymentEntity> findFirstByTenantIdAndApplicationIdAndActiveTrue(String tenantId, Long applicationId);

    Page<DeploymentEntity> findByTenantIdAndApplicationId(String tenantId, Long applicationId, Pageable pageable);

    @Query("select coalesce(max(d.version), 0) from DeploymentEntity d "
            + "where d.tenantId = :tenantId and d.applicationId = :applicationId")
    int maxVersion(@Param("tenantId") String tenantId, @Param("applicationId") Long applicationId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update DeploymentEntity d set d.active = false "
            + "where d.tenantId = :tenantId and d.applicationId = :applicationId and d.active = true")
    int deactivateAll(@Param("tenantId") String tenantId, @Param("applicationId") Long applicationId);
}
