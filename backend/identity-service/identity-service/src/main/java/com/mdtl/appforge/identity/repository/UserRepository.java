package com.mdtl.appforge.identity.repository;

import com.mdtl.appforge.identity.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByIdAndTenantId(Long id, String tenantId);

    Optional<UserEntity> findByTenantIdAndUsernameIgnoreCase(String tenantId, String username);

    boolean existsByTenantIdAndUsernameIgnoreCase(String tenantId, String username);

    long countByTenantId(String tenantId);

    @Query("""
            select u from UserEntity u
            where u.tenantId = :tenantId
              and (:enabled is null or u.enabled = :enabled)
              and (:search is null
                   or lower(u.username) like lower(concat('%', :search, '%'))
                   or lower(u.email) like lower(concat('%', :search, '%'))
                   or lower(u.displayName) like lower(concat('%', :search, '%')))
            """)
    Page<UserEntity> search(@Param("tenantId") String tenantId,
                            @Param("enabled") Boolean enabled,
                            @Param("search") String search,
                            Pageable pageable);
}
