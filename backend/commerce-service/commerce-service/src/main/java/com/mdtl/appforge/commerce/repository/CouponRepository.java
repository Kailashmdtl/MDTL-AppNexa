package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.CouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<CouponEntity, Long> {

    List<CouponEntity> findByTenantIdAndAppIdOrderByCodeAsc(String tenantId, Long appId);

    Optional<CouponEntity> findByIdAndTenantIdAndAppId(Long id, String tenantId, Long appId);

    Optional<CouponEntity> findByAppIdAndCode(Long appId, String code);

    boolean existsByAppIdAndCode(Long appId, String code);

    boolean existsByAppIdAndCodeAndIdNot(Long appId, String code, Long id);
}
