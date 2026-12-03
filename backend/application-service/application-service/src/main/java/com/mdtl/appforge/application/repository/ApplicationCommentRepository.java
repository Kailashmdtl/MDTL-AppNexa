package com.mdtl.appforge.application.repository;

import com.mdtl.appforge.application.entity.ApplicationCommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationCommentRepository extends JpaRepository<ApplicationCommentEntity, Long> {

    List<ApplicationCommentEntity> findByTenantIdAndApplicationIdOrderByCreatedAtAscIdAsc(String tenantId,
                                                                                         Long applicationId);

    Optional<ApplicationCommentEntity> findByIdAndTenantIdAndApplicationId(Long id, String tenantId,
                                                                          Long applicationId);
}
