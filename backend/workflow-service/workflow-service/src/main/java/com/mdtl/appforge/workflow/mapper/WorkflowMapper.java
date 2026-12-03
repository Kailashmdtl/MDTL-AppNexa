package com.mdtl.appforge.workflow.mapper;

import com.mdtl.appforge.workflow.dto.request.WorkflowDefinitionRequest;
import com.mdtl.appforge.workflow.dto.response.WorkflowDefinitionResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowHistoryResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import com.mdtl.appforge.workflow.entity.WorkflowHistoryEntity;
import com.mdtl.appforge.workflow.entity.WorkflowInstanceEntity;
import org.springframework.stereotype.Component;

@Component
public class WorkflowMapper {

    public void update(WorkflowDefinitionEntity e, WorkflowDefinitionRequest r) {
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setEntityKey(r.key());
        e.setStepsJson(JsonSupport.write(r.steps()));
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }

    public WorkflowDefinitionResponse toResponse(WorkflowDefinitionEntity e) {
        return new WorkflowDefinitionResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(),
                e.getDescription(), e.getEntityKey(), JsonSupport.steps(e.getStepsJson()), e.getVersion(),
                e.isActive(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }

    public WorkflowInstanceResponse toResponse(WorkflowInstanceEntity e) {
        return new WorkflowInstanceResponse(e.getId(), e.getTenantId(), e.getDefinitionId(),
                e.getDefinitionVersion(), e.getApplicationId(), e.getRecordRef(), JsonSupport.map(e.getDataJson()),
                e.getStatus(), e.getCurrentStep(), e.getApproverRole(), e.getApproverUserId(), e.getStartedBy(),
                e.getStartedAt(), e.getCompletedAt(),
                e.getHistory().stream().map(WorkflowMapper::toResponse).toList());
    }

    private static WorkflowHistoryResponse toResponse(WorkflowHistoryEntity h) {
        return new WorkflowHistoryResponse(h.getStepName(), h.getActor(), h.getDecision(), h.getComment(),
                h.getActedAt());
    }
}
