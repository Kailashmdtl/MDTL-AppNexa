package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.WebhookDeliveryEntity;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDeliveryEntity, Long> {

    Page<WebhookDeliveryEntity> findByTenantIdAndWebhookId(String tenantId, Long webhookId, Pageable pageable);

    List<WebhookDeliveryEntity> findByDeliveryIdOrderByAttemptAsc(String deliveryId);

    void deleteByWebhookId(Long webhookId);
}
