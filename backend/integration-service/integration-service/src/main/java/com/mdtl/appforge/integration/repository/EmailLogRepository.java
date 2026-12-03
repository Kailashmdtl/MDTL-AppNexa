package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.EmailLogEntity;

public interface EmailLogRepository extends JpaRepository<EmailLogEntity, Long> {

    Page<EmailLogEntity> findByTenantId(String tenantId, Pageable pageable);
}
