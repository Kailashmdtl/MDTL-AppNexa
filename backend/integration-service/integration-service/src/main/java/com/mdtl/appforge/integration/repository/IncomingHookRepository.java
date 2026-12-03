package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.IncomingHookEntity;

public interface IncomingHookRepository extends JpaRepository<IncomingHookEntity, Long> {

    Optional<IncomingHookEntity> findByIdAndTenantId(Long id, String tenantId);

    Optional<IncomingHookEntity> findByTokenHash(String tokenHash);

    Page<IncomingHookEntity> findByTenantIdAndApplicationId(String tenantId, Long applicationId, Pageable pageable);

    Page<IncomingHookEntity> findByTenantId(String tenantId, Pageable pageable);
}
