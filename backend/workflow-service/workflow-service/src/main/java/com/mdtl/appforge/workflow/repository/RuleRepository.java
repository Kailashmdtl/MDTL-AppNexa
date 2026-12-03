package com.mdtl.appforge.workflow.repository;

import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.entity.RuleEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RuleRepository extends JpaRepository<RuleEntity, Long> {

    Optional<RuleEntity> findByIdAndTenantId(Long id, String tenantId);

    /** Enabled rules for one trigger + entity/form key, in execution order. */
    List<RuleEntity> findByTenantIdAndApplicationIdAndTriggerAndEntityKeyAndEnabledTrueOrderByPriorityAscIdAsc(
            String tenantId, Long applicationId, RuleTrigger trigger, String entityKey);

    @Query("""
            select r from RuleEntity r
            where r.tenantId = :tenantId
              and (:applicationId is null or r.applicationId = :applicationId)
              and (:trigger is null or r.trigger = :trigger)
              and (:entityKey is null or r.entityKey = :entityKey)
            """)
    Page<RuleEntity> search(@Param("tenantId") String tenantId,
                            @Param("applicationId") Long applicationId,
                            @Param("trigger") RuleTrigger trigger,
                            @Param("entityKey") String entityKey,
                            Pageable pageable);
}
