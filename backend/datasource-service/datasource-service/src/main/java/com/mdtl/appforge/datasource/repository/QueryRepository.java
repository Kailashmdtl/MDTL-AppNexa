package com.mdtl.appforge.datasource.repository;

import com.mdtl.appforge.datasource.entity.QueryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface QueryRepository extends JpaRepository<QueryEntity, Long> {

    Optional<QueryEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByTenantIdAndApplicationIdAndName(String tenantId, Long applicationId, String name);

    boolean existsByTenantIdAndApplicationIdAndNameAndIdNot(String tenantId, Long applicationId, String name, Long id);

    boolean existsByDatasourceId(Long datasourceId);

    @Query("""
            select q from QueryEntity q
            where q.tenantId = :tenantId
              and (:applicationId is null or q.applicationId = :applicationId)
              and (:datasourceId is null or q.datasourceId = :datasourceId)
            """)
    Page<QueryEntity> search(@Param("tenantId") String tenantId,
                             @Param("applicationId") Long applicationId,
                             @Param("datasourceId") Long datasourceId,
                             Pageable pageable);
}
