package com.mdtl.appforge.workflow.service.impl;

import com.mdtl.appforge.workflow.dto.request.WorkflowDefinitionRequest;
import com.mdtl.appforge.workflow.dto.request.WorkflowStepDto;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowDefinitionResponse;
import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import com.mdtl.appforge.workflow.exception.BusinessRuleException;
import com.mdtl.appforge.workflow.exception.ResourceNotFoundException;
import com.mdtl.appforge.workflow.mapper.WorkflowMapper;
import com.mdtl.appforge.workflow.repository.WorkflowDefinitionRepository;
import com.mdtl.appforge.workflow.repository.WorkflowInstanceRepository;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.WorkflowDefinitionService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class WorkflowDefinitionServiceImpl implements WorkflowDefinitionService {

    public static final String END = "END";

    private final WorkflowDefinitionRepository repository;
    private final WorkflowInstanceRepository instanceRepository;
    private final WorkflowMapper mapper;
    private final CurrentUser currentUser;

    public WorkflowDefinitionServiceImpl(WorkflowDefinitionRepository repository,
                                         WorkflowInstanceRepository instanceRepository, WorkflowMapper mapper,
                                         CurrentUser currentUser) {
        this.repository = repository;
        this.instanceRepository = instanceRepository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    public WorkflowDefinitionResponse create(String tenantId, WorkflowDefinitionRequest request) {
        validateSteps(request.steps());
        WorkflowDefinitionEntity e = new WorkflowDefinitionEntity();
        mapper.update(e, request);
        e.setTenantId(tenantId);
        e.setVersion(1);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public WorkflowDefinitionResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WorkflowDefinitionResponse> search(String tenantId, Long applicationId, Boolean active,
                                                           Pageable pageable) {
        return PageResponse.of(repository.search(tenantId, applicationId, active, pageable), mapper::toResponse);
    }

    @Override
    public WorkflowDefinitionResponse update(String tenantId, Long id, WorkflowDefinitionRequest request) {
        validateSteps(request.steps());
        WorkflowDefinitionEntity e = find(tenantId, id);
        mapper.update(e, request);
        e.setVersion(e.getVersion() + 1);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public WorkflowDefinitionResponse setActive(String tenantId, Long id, boolean active) {
        WorkflowDefinitionEntity e = find(tenantId, id);
        e.setActive(active);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        WorkflowDefinitionEntity e = find(tenantId, id);
        if (instanceRepository.existsByDefinitionId(id)) {
            throw new BusinessRuleException("This workflow has instances; deactivate it instead of deleting");
        }
        repository.delete(e);
    }

    /** Step names unique, exactly one approver, transitions point to existing steps or END. */
    static void validateSteps(List<WorkflowStepDto> steps) {
        Set<String> names = new HashSet<>();
        for (WorkflowStepDto s : steps) {
            String name = s.name().trim();
            if (END.equalsIgnoreCase(name)) {
                throw new BusinessRuleException("'END' is reserved and cannot be a step name");
            }
            if (!names.add(name)) {
                throw new BusinessRuleException("Duplicate step name: " + name);
            }
            boolean role = StringUtils.hasText(s.approverRole());
            boolean user = StringUtils.hasText(s.approverUserId());
            if (role == user) {
                throw new BusinessRuleException("Step '" + name + "' needs exactly one of approverRole or approverUserId");
            }
        }
        for (WorkflowStepDto s : steps) {
            checkTarget(s.name(), "onApprove", s.onApprove(), names);
            checkTarget(s.name(), "onReject", s.onReject(), names);
        }
    }

    private static void checkTarget(String step, String field, String target, Set<String> names) {
        if (StringUtils.hasText(target) && !END.equalsIgnoreCase(target.trim()) && !names.contains(target.trim())) {
            throw new BusinessRuleException("Step '" + step + "' " + field + " points to unknown step '" + target + "'");
        }
    }

    private WorkflowDefinitionEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow definition", id));
    }
}
