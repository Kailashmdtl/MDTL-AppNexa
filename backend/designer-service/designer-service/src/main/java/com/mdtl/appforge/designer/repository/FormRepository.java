package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.FormEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FormRepository extends JpaRepository<FormEntity, Long> {

    Optional<FormEntity> findByIdAndTenantId(Long id, String tenantId);

    @Query("""
            select f from FormEntity f
            where f.tenantId = :tenantId
              and (:applicationId is null or f.applicationId = :applicationId)
              and (:search is null or lower(f.name) like lower(concat('%', :search, '%')))
            """)
    Page<FormEntity> search(@Param("tenantId") String tenantId,
                            @Param("applicationId") Long applicationId,
                            @Param("search") String search,
                            Pageable pageable);
}
