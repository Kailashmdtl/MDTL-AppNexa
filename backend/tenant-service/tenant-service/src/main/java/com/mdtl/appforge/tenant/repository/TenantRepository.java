package com.mdtl.appforge.tenant.repository;

import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.entity.TenantEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TenantRepository extends JpaRepository<TenantEntity, Long> {

    Optional<TenantEntity> findByCode(String code);

    boolean existsByCode(String code);

    @Query("""
            select t from TenantEntity t
            where (:status is null or t.status = :status)
              and (:search is null
                   or lower(t.name) like lower(concat('%', :search, '%'))
                   or lower(t.code) like lower(concat('%', :search, '%')))
            """)
    Page<TenantEntity> search(@Param("status") TenantStatus status,
                              @Param("search") String search,
                              Pageable pageable);
}
