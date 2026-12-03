package com.mdtl.appforge.datasource.repository;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DatasourceRepository extends JpaRepository<DatasourceEntity, Long> {

    Optional<DatasourceEntity> findByIdAndTenantId(Long id, String tenantId);

    boolean existsByTenantIdAndName(String tenantId, String name);

    boolean existsByTenantIdAndNameAndIdNot(String tenantId, String name, Long id);

    @Query("""
            select d from DatasourceEntity d
            where d.tenantId = :tenantId
              and (:type is null or d.type = :type)
              and (:search is null or lower(d.name) like lower(concat('%', :search, '%')))
            """)
    Page<DatasourceEntity> search(@Param("tenantId") String tenantId,
                                  @Param("type") DatasourceType type,
                                  @Param("search") String search,
                                  Pageable pageable);
}
