package com.mdtl.appforge.application.repository;

import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, Long> {

    Optional<ApplicationEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByTenantIdAndSlug(String tenantId, String slug);

    boolean existsByTenantIdAndSlugAndIdNot(String tenantId, String slug, Long id);

    @Query("""
            select a from ApplicationEntity a
            where a.tenantId = :tenantId
              and (:status is null or a.status = :status)
              and (:folder is null or a.folder = :folder)
              and (:search is null
                   or lower(a.name) like lower(concat('%', :search, '%'))
                   or lower(a.slug) like lower(concat('%', :search, '%')))
            """)
    Page<ApplicationEntity> search(@Param("tenantId") String tenantId,
                                   @Param("status") ApplicationStatus status,
                                   @Param("folder") String folder,
                                   @Param("search") String search,
                                   Pageable pageable);
}
