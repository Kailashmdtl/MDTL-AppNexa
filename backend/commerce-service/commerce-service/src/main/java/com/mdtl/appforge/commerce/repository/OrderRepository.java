package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long>, JpaSpecificationExecutor<OrderEntity> {

    Optional<OrderEntity> findByIdAndTenantIdAndAppId(Long id, String tenantId, Long appId);

    Optional<OrderEntity> findByAppIdAndOrderNumber(Long appId, String orderNumber);

    Page<OrderEntity> findByAppIdAndMemberId(Long appId, Long memberId, Pageable pageable);

    long countByAppId(Long appId);
}
