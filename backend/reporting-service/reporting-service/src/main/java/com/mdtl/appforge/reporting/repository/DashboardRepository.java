package com.mdtl.appforge.reporting.repository;

import com.mdtl.appforge.reporting.entity.DashboardEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DashboardRepository extends JpaRepository<DashboardEntity, Long> {

    Optional<DashboardEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByTenantIdAndApplicationIdAndName(String tenantId, Long applicationId, String name);

    boolean existsByTenantIdAndApplicationIdAndNameAndIdNot(String tenantId, Long applicationId, String name, Long id);

    @Query("""
            select d from DashboardEntity d
            where d.tenantId = :tenantId
              and (:applicationId is null or d.applicationId = :applicationId)
              and (:search is null or lower(d.name) like lower(concat('%', :search, '%')))
            """)
    Page<DashboardEntity> search(@Param("tenantId") String tenantId,
                                 @Param("applicationId") Long applicationId,
                                 @Param("search") String search,
                                 Pageable pageable);
}
