package com.mdtl.appforge.workflow.service;

import com.mdtl.appforge.workflow.dto.request.WorkflowDefinitionRequest;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowDefinitionResponse;
import org.springframework.data.domain.Pageable;

public interface WorkflowDefinitionService {

    WorkflowDefinitionResponse create(String tenantId, WorkflowDefinitionRequest request);

    WorkflowDefinitionResponse get(String tenantId, Long id);

    PageResponse<WorkflowDefinitionResponse> search(String tenantId, Long applicationId, Boolean active,
                                                    Pageable pageable);

    /** Every update bumps the version; running instances keep the steps they started with. */
    WorkflowDefinitionResponse update(String tenantId, Long id, WorkflowDefinitionRequest request);

    WorkflowDefinitionResponse setActive(String tenantId, Long id, boolean active);

    void delete(String tenantId, Long id);
}
