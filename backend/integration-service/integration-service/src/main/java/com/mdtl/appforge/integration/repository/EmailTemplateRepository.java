package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.EmailTemplateEntity;

public interface EmailTemplateRepository extends JpaRepository<EmailTemplateEntity, Long> {

    Optional<EmailTemplateEntity> findByIdAndTenantId(Long id, String tenantId);

    Page<EmailTemplateEntity> findByTenantId(String tenantId, Pageable pageable);

    boolean existsByTenantIdAndName(String tenantId, String name);

    boolean existsByTenantIdAndNameAndIdNot(String tenantId, String name, Long id);
}
