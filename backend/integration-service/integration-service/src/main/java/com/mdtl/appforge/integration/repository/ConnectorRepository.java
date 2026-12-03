package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.ConnectorEntity;

public interface ConnectorRepository extends JpaRepository<ConnectorEntity, Long> {

    Optional<ConnectorEntity> findByIdAndTenantId(Long id, String tenantId);

    Page<ConnectorEntity> findByTenantId(String tenantId, Pageable pageable);

    boolean existsByTenantIdAndName(String tenantId, String name);

    boolean existsByTenantIdAndNameAndIdNot(String tenantId, String name, Long id);
}
