package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.SiteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SiteRepository extends JpaRepository<SiteEntity, Long> {

    Optional<SiteEntity> findByTenantIdAndApplicationId(String tenantId, Long applicationId);
}
