package com.mdtl.appforge.reporting.repository;

import com.mdtl.appforge.reporting.entity.ReportEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReportRepository extends JpaRepository<ReportEntity, Long> {

    Optional<ReportEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByTenantIdAndApplicationIdAndName(String tenantId, Long applicationId, String name);

    boolean existsByTenantIdAndApplicationIdAndNameAndIdNot(String tenantId, Long applicationId, String name, Long id);

    @Query("""
            select r from ReportEntity r
            where r.tenantId = :tenantId
              and (:applicationId is null or r.applicationId = :applicationId)
              and (:search is null or lower(r.name) like lower(concat('%', :search, '%')))
            """)
    Page<ReportEntity> search(@Param("tenantId") String tenantId,
                              @Param("applicationId") Long applicationId,
                              @Param("search") String search,
                              Pageable pageable);
}
