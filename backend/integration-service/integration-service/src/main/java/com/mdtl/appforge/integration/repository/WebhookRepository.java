package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.WebhookEntity;

public interface WebhookRepository extends JpaRepository<WebhookEntity, Long> {

    Optional<WebhookEntity> findByIdAndTenantId(Long id, String tenantId);

    Page<WebhookEntity> findByTenantIdAndApplicationId(String tenantId, Long applicationId, Pageable pageable);

    Page<WebhookEntity> findByTenantId(String tenantId, Pageable pageable);

    List<WebhookEntity> findByTenantIdAndApplicationIdAndEnabledTrue(String tenantId, Long applicationId);
}
