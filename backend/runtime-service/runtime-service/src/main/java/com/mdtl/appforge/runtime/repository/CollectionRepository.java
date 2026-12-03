package com.mdtl.appforge.runtime.repository;

import com.mdtl.appforge.runtime.entity.CollectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CollectionRepository extends JpaRepository<CollectionEntity, Long> {

    List<CollectionEntity> findByTenantIdAndAppIdOrderByKeyAsc(String tenantId, Long appId);

    Optional<CollectionEntity> findByTenantIdAndAppIdAndKey(String tenantId, Long appId, String key);

    boolean existsByTenantIdAndAppIdAndKey(String tenantId, Long appId, String key);
}
