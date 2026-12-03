package com.mdtl.appforge.runtime.repository;

import com.mdtl.appforge.runtime.entity.SiteMemberEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SiteMemberRepository extends JpaRepository<SiteMemberEntity, Long> {

    Optional<SiteMemberEntity> findByTenantIdAndAppIdAndEmail(String tenantId, Long appId, String email);

    Optional<SiteMemberEntity> findByIdAndTenantIdAndAppId(Long id, String tenantId, Long appId);

    boolean existsByTenantIdAndAppIdAndEmail(String tenantId, Long appId, String email);

    /** search is a lower-case LIKE pattern (e.g. %ann%) or null for all members. */
    @Query("""
            select m from SiteMemberEntity m
            where m.tenantId = :tenantId and m.appId = :appId
              and (:search is null or lower(m.email) like :search or lower(m.displayName) like :search)
            """)
    Page<SiteMemberEntity> search(@Param("tenantId") String tenantId, @Param("appId") Long appId,
                                  @Param("search") String search, Pageable pageable);
}
