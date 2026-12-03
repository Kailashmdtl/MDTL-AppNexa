package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.PageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PageRepository extends JpaRepository<PageEntity, Long> {

    Optional<PageEntity> findByIdAndTenantId(Long id, String tenantId);

    List<PageEntity> findByTenantIdAndApplicationIdOrderBySortOrderAscIdAsc(String tenantId, Long applicationId);

    boolean existsByTenantIdAndApplicationIdAndSlug(String tenantId, Long applicationId, String slug);

    boolean existsByTenantIdAndApplicationIdAndSlugAndIdNot(String tenantId, Long applicationId, String slug, Long id);

    /** Clears the home flag on every other page of the application. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update PageEntity p set p.home = false
            where p.tenantId = :tenantId and p.applicationId = :applicationId and p.home = true and p.id <> :keepId
            """)
    int clearHome(@Param("tenantId") String tenantId, @Param("applicationId") Long applicationId,
                  @Param("keepId") Long keepId);
}
