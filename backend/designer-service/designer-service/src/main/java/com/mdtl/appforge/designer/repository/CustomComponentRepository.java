package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.CustomComponentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomComponentRepository extends JpaRepository<CustomComponentEntity, Long> {

    Optional<CustomComponentEntity> findByIdAndTenantId(Long id, String tenantId);

    @Query("""
            select c from CustomComponentEntity c
            where c.tenantId = :tenantId
              and (:search is null
                   or lower(c.name) like lower(concat('%', :search, '%'))
                   or lower(c.type) like lower(concat('%', :search, '%')))
            """)
    Page<CustomComponentEntity> search(@Param("tenantId") String tenantId,
                                       @Param("search") String search,
                                       Pageable pageable);
}
