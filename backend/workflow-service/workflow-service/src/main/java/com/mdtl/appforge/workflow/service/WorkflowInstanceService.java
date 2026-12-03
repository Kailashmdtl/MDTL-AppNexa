package com.mdtl.appforge.workflow.service;

import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.dto.request.StartWorkflowRequest;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.security.Caller;
import org.springframework.data.domain.Pageable;

public interface WorkflowInstanceService {

    WorkflowInstanceResponse start(String tenantId, StartWorkflowRequest request, Caller caller);

    WorkflowInstanceResponse get(String tenantId, Long id);

    PageResponse<WorkflowInstanceResponse> search(String tenantId, WorkflowStatus status, Long definitionId,
                                                  String recordRef, Pageable pageable);

    WorkflowInstanceResponse approve(String tenantId, Long id, String comment, Caller caller);

    WorkflowInstanceResponse reject(String tenantId, Long id, String comment, Caller caller);

    WorkflowInstanceResponse cancel(String tenantId, Long id, String comment, Caller caller);

    /** RUNNING instances whose current step waits for this user (by user id or role). */
    PageResponse<WorkflowInstanceResponse> pendingTasks(String tenantId, Caller caller, Pageable pageable);
}
