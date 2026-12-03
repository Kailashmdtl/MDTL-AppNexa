package com.mdtl.appforge.application.repository;

import com.mdtl.appforge.application.entity.ApplicationCollaboratorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationCollaboratorRepository extends JpaRepository<ApplicationCollaboratorEntity, Long> {

    List<ApplicationCollaboratorEntity> findByTenantIdAndApplicationIdOrderByIdAsc(String tenantId, Long applicationId);

    Optional<ApplicationCollaboratorEntity> findByIdAndTenantIdAndApplicationId(Long id, String tenantId,
                                                                               Long applicationId);

    boolean existsByApplicationIdAndUserId(Long applicationId, String userId);
}
