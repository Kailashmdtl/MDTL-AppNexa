package com.mdtl.appforge.workflow.repository;

import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinitionEntity, Long> {

    Optional<WorkflowDefinitionEntity> findByIdAndTenantId(Long id, String tenantId);

    @Query("""
            select d from WorkflowDefinitionEntity d
            where d.tenantId = :tenantId
              and (:applicationId is null or d.applicationId = :applicationId)
              and (:active is null or d.active = :active)
            """)
    Page<WorkflowDefinitionEntity> search(@Param("tenantId") String tenantId,
                                          @Param("applicationId") Long applicationId,
                                          @Param("active") Boolean active,
                                          Pageable pageable);
}
