package com.mdtl.appforge.integration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import com.mdtl.appforge.integration.entity.IncomingEventEntity;

public interface IncomingEventRepository extends JpaRepository<IncomingEventEntity, Long> {

    Page<IncomingEventEntity> findByTenantIdAndHookId(String tenantId, Long hookId, Pageable pageable);

    void deleteByHookId(Long hookId);
}
