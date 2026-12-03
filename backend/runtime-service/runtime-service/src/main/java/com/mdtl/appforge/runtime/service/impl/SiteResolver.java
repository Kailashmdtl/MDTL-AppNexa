package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.repository.DeploymentRepository;
import org.springframework.stereotype.Component;

/** Resolves a public site slug to its ACTIVE deployment (404 when the app has none). */
@Component
public class SiteResolver {

    private final DeploymentRepository repository;

    public SiteResolver(DeploymentRepository repository) {
        this.repository = repository;
    }

    public DeploymentEntity active(String tenantId, String slug) {
        return repository.findFirstByTenantIdAndAppSlugAndActiveTrueOrderByVersionDesc(tenantId, slug)
                .orElseThrow(() -> new ResourceNotFoundException("Published site", slug));
    }
}
