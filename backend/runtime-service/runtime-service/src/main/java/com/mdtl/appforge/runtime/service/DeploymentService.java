package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.dto.request.DeployRequest;
import com.mdtl.appforge.runtime.dto.response.DeploymentResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface DeploymentService {

    DeploymentResponse deploy(String tenantId, Long applicationId, DeployRequest request);

    PageResponse<DeploymentResponse> list(String tenantId, Long applicationId, Pageable pageable);

    DeploymentResponse get(String tenantId, Long applicationId, Long deploymentId);

    DeploymentResponse getActiveBySlug(String tenantId, String slug);

    DeploymentResponse rollback(String tenantId, Long applicationId, Long deploymentId);
}
