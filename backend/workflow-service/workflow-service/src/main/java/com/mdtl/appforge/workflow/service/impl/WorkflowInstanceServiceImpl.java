package com.mdtl.appforge.workflow.service.impl;

import com.mdtl.appforge.workflow.constants.Decision;
import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.dto.request.StartWorkflowRequest;
import com.mdtl.appforge.workflow.dto.request.WorkflowStepDto;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import com.mdtl.appforge.workflow.entity.WorkflowHistoryEntity;
import com.mdtl.appforge.workflow.entity.WorkflowInstanceEntity;
import com.mdtl.appforge.workflow.exception.BusinessRuleException;
import com.mdtl.appforge.workflow.exception.ForbiddenException;
import com.mdtl.appforge.workflow.exception.ResourceNotFoundException;
import com.mdtl.appforge.workflow.expression.ExpressionEvaluator;
import com.mdtl.appforge.workflow.expression.ExpressionException;
import com.mdtl.appforge.workflow.mapper.JsonSupport;
import com.mdtl.appforge.workflow.mapper.WorkflowMapper;
import com.mdtl.appforge.workflow.repository.WorkflowDefinitionRepository;
import com.mdtl.appforge.workflow.repository.WorkflowInstanceRepository;
import com.mdtl.appforge.workflow.security.Caller;
import com.mdtl.appforge.workflow.service.WorkflowInstanceService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.mdtl.appforge.workflow.service.impl.WorkflowDefinitionServiceImpl.END;

/**
 * Approval-flow state machine. RUNNING -> APPROVED | REJECTED | CANCELLED. Each instance keeps a snapshot of the
 * definition's steps. Steps whose condition is false (against the instance data) are skipped automatically.
 */
@Service
@Transactional
public class WorkflowInstanceServiceImpl implements WorkflowInstanceService {

    private static final String SYSTEM = "system";
    private static final Set<String> NO_ROLES = Set.of("__no_role__");

    private final WorkflowInstanceRepository repository;
    private final WorkflowDefinitionRepository definitionRepository;
    private final WorkflowMapper mapper;
    private final ExpressionEvaluator evaluator;

    public WorkflowInstanceServiceImpl(WorkflowInstanceRepository repository,
                                       WorkflowDefinitionRepository definitionRepository, WorkflowMapper mapper,
                                       ExpressionEvaluator evaluator) {
        this.repository = repository;
        this.definitionRepository = definitionRepository;
        this.mapper = mapper;
        this.evaluator = evaluator;
    }

    @Override
    public WorkflowInstanceResponse start(String tenantId, StartWorkflowRequest request, Caller caller) {
        WorkflowDefinitionEntity def = definitionRepository.findByIdAndTenantId(request.definitionId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow definition", request.definitionId()));
        if (!def.isActive()) {
            throw new BusinessRuleException("Workflow '" + def.getName() + "' is not active");
        }
        List<WorkflowStepDto> steps = JsonSupport.steps(def.getStepsJson());
        if (steps.isEmpty()) {
            throw new BusinessRuleException("Workflow '" + def.getName() + "' has no steps");
        }
        WorkflowInstanceEntity e = new WorkflowInstanceEntity();
        e.setTenantId(tenantId);
        e.setDefinitionId(def.getId());
        e.setDefinitionVersion(def.getVersion());
        e.setApplicationId(def.getApplicationId());
        e.setRecordRef(request.recordRef().trim());
        e.setDataJson(JsonSupport.write(JsonSupport.copy(request.data())));
        e.setStepsJson(def.getStepsJson());
        e.setStatus(WorkflowStatus.RUNNING);
        e.setStartedBy(caller.userId());
        e.addHistory(WorkflowHistoryEntity.of(null, caller.userId(), Decision.STARTED, null));
        enter(e, steps, steps.get(0).name());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public WorkflowInstanceResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WorkflowInstanceResponse> search(String tenantId, WorkflowStatus status, Long definitionId,
                                                         String recordRef, Pageable pageable) {
        String ref = StringUtils.hasText(recordRef) ? recordRef.trim() : null;
        return PageResponse.of(repository.search(tenantId, status, definitionId, ref, pageable), mapper::toResponse);
    }

    @Override
    public WorkflowInstanceResponse approve(String tenantId, Long id, String comment, Caller caller) {
        WorkflowInstanceEntity e = findRunning(tenantId, id);
        checkApprover(e, caller);
        List<WorkflowStepDto> steps = JsonSupport.steps(e.getStepsJson());
        WorkflowStepDto step = step(steps, e.getCurrentStep());
        e.addHistory(WorkflowHistoryEntity.of(step.name(), caller.userId(), Decision.APPROVED, comment));
        enter(e, steps, nextOnApprove(steps, step));
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public WorkflowInstanceResponse reject(String tenantId, Long id, String comment, Caller caller) {
        if (!StringUtils.hasText(comment)) {
            throw new BusinessRuleException("A comment is required to reject");
        }
        WorkflowInstanceEntity e = findRunning(tenantId, id);
        checkApprover(e, caller);
        List<WorkflowStepDto> steps = JsonSupport.steps(e.getStepsJson());
        WorkflowStepDto step = step(steps, e.getCurrentStep());
        e.addHistory(WorkflowHistoryEntity.of(step.name(), caller.userId(), Decision.REJECTED, comment));
        String target = step.onReject();
        if (!StringUtils.hasText(target) || END.equalsIgnoreCase(target.trim())) {
            finish(e, WorkflowStatus.REJECTED);
        } else {
            enter(e, steps, target.trim());
        }
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public WorkflowInstanceResponse cancel(String tenantId, Long id, String comment, Caller caller) {
        WorkflowInstanceEntity e = findRunning(tenantId, id);
        if (!caller.isAdmin() && !caller.userId().equals(e.getStartedBy())) {
            throw new ForbiddenException("Only the user who started the workflow or an ADMIN can cancel it");
        }
        e.addHistory(WorkflowHistoryEntity.of(e.getCurrentStep(), caller.userId(), Decision.CANCELLED, comment));
        finish(e, WorkflowStatus.CANCELLED);
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WorkflowInstanceResponse> pendingTasks(String tenantId, Caller caller, Pageable pageable) {
        Set<String> roles = caller.roles().isEmpty() ? NO_ROLES : caller.roles();
        return PageResponse.of(repository.findPendingFor(tenantId, caller.userId(), roles, pageable),
                mapper::toResponse);
    }

    // ------------------------------------------------------------------ state machine

    /** Moves to the named step (or END), skipping steps whose condition is false. */
    void enter(WorkflowInstanceEntity e, List<WorkflowStepDto> steps, String target) {
        Map<String, Object> data = JsonSupport.map(e.getDataJson());
        String next = target;
        for (int guard = 0; guard <= steps.size(); guard++) {
            if (next == null || END.equalsIgnoreCase(next)) {
                finish(e, WorkflowStatus.APPROVED);
                return;
            }
            WorkflowStepDto step = step(steps, next);
            if (conditionHolds(step, data)) {
                e.setCurrentStep(step.name());
                e.setApproverRole(StringUtils.hasText(step.approverRole()) ? step.approverRole().trim() : null);
                e.setApproverUserId(StringUtils.hasText(step.approverUserId()) ? step.approverUserId().trim() : null);
                return;
            }
            e.addHistory(WorkflowHistoryEntity.of(step.name(), SYSTEM, Decision.SKIPPED, "Condition not met"));
            next = nextOnApprove(steps, step);
        }
        throw new BusinessRuleException("Workflow steps form a loop of skipped steps");
    }

    private boolean conditionHolds(WorkflowStepDto step, Map<String, Object> data) {
        try {
            return evaluator.test(step.condition(), data);
        } catch (ExpressionException ex) {
            throw new BusinessRuleException("Condition of step '" + step.name() + "' failed: " + ex.getMessage());
        }
    }

    static String nextOnApprove(List<WorkflowStepDto> steps, WorkflowStepDto step) {
        if (StringUtils.hasText(step.onApprove())) {
            return step.onApprove().trim();
        }
        int idx = steps.indexOf(step);
        return idx + 1 < steps.size() ? steps.get(idx + 1).name() : END;
    }

    private static WorkflowStepDto step(List<WorkflowStepDto> steps, String name) {
        return steps.stream().filter(s -> s.name().equals(name)).findFirst()
                .orElseThrow(() -> new BusinessRuleException("Unknown workflow step: " + name));
    }

    private static void finish(WorkflowInstanceEntity e, WorkflowStatus status) {
        e.setStatus(status);
        e.setCurrentStep(null);
        e.setApproverRole(null);
        e.setApproverUserId(null);
        e.setCompletedAt(Instant.now());
    }

    private static void checkApprover(WorkflowInstanceEntity e, Caller caller) {
        if (caller.isAdmin()) {
            return;
        }
        boolean allowed = e.getApproverUserId() != null
                ? e.getApproverUserId().equals(caller.userId())
                : caller.hasRole(e.getApproverRole());
        if (!allowed) {
            throw new ForbiddenException("You are not the approver of step '" + e.getCurrentStep() + "'");
        }
    }

    private WorkflowInstanceEntity findRunning(String tenantId, Long id) {
        WorkflowInstanceEntity e = find(tenantId, id);
        if (e.getStatus() != WorkflowStatus.RUNNING) {
            throw new BusinessRuleException("Workflow instance is already " + e.getStatus());
        }
        return e;
    }

    private WorkflowInstanceEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow instance", id));
    }
}
