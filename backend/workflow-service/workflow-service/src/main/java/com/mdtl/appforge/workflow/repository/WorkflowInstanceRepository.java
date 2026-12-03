package com.mdtl.appforge.workflow.repository;

import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.entity.WorkflowInstanceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstanceEntity, Long> {

    Optional<WorkflowInstanceEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByDefinitionIdAndStatus(Long definitionId, WorkflowStatus status);

    boolean existsByDefinitionId(Long definitionId);

    @Query("""
            select i from WorkflowInstanceEntity i
            where i.tenantId = :tenantId
              and (:status is null or i.status = :status)
              and (:definitionId is null or i.definitionId = :definitionId)
              and (:recordRef is null or i.recordRef = :recordRef)
            """)
    Page<WorkflowInstanceEntity> search(@Param("tenantId") String tenantId,
                                        @Param("status") WorkflowStatus status,
                                        @Param("definitionId") Long definitionId,
                                        @Param("recordRef") String recordRef,
                                        Pageable pageable);

    /** RUNNING instances waiting for this user, either by user id or by one of the roles. Roles must not be empty. */
    @Query("""
            select i from WorkflowInstanceEntity i
            where i.tenantId = :tenantId
              and i.status = com.mdtl.appforge.workflow.constants.WorkflowStatus.RUNNING
              and (i.approverUserId = :userId or (i.approverUserId is null and i.approverRole in :roles))
            """)
    Page<WorkflowInstanceEntity> findPendingFor(@Param("tenantId") String tenantId,
                                                @Param("userId") String userId,
                                                @Param("roles") Collection<String> roles,
                                                Pageable pageable);
}
