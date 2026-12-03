package com.mdtl.appforge.tenant.repository;

import com.mdtl.appforge.tenant.entity.WorkspaceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface WorkspaceRepository extends JpaRepository<WorkspaceEntity, Long> {

    Optional<WorkspaceEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByTenantIdAndSlug(String tenantId, String slug);

    boolean existsByTenantIdAndSlugAndIdNot(String tenantId, String slug, Long id);

    long countByTenantId(String tenantId);

    @Query("""
            select w from WorkspaceEntity w
            where w.tenantId = :tenantId
              and (:search is null
                   or lower(w.name) like lower(concat('%', :search, '%'))
                   or lower(w.slug) like lower(concat('%', :search, '%')))
            """)
    Page<WorkspaceEntity> search(@Param("tenantId") String tenantId,
                                 @Param("search") String search,
                                 Pageable pageable);
}
