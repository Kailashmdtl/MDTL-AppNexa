package com.mdtl.appforge.workflow.service;

import com.mdtl.appforge.workflow.dto.request.WorkflowDefinitionRequest;
import com.mdtl.appforge.workflow.dto.request.WorkflowStepDto;
import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import com.mdtl.appforge.workflow.exception.BusinessRuleException;
import com.mdtl.appforge.workflow.mapper.WorkflowMapper;
import com.mdtl.appforge.workflow.repository.WorkflowDefinitionRepository;
import com.mdtl.appforge.workflow.repository.WorkflowInstanceRepository;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.impl.WorkflowDefinitionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WorkflowDefinitionServiceImplTest {

    private WorkflowDefinitionRepository repo;
    private WorkflowInstanceRepository instances;
    private WorkflowDefinitionServiceImpl service;

    @BeforeEach
    void setUp() {
        repo = mock(WorkflowDefinitionRepository.class);
        instances = mock(WorkflowInstanceRepository.class);
        CurrentUser cu = mock(CurrentUser.class);
        when(cu.id()).thenReturn("u1");
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new WorkflowDefinitionServiceImpl(repo, instances, new WorkflowMapper(), cu);
    }

    private static WorkflowDefinitionRequest req(WorkflowStepDto... steps) {
        return new WorkflowDefinitionRequest(1L, "Leave", null, "leave", List.of(steps), null);
    }

    @Test
    void createStartsAtVersionOneAndUpdateBumps() {
        var created = service.create("default", req(new WorkflowStepDto("m", "MANAGER", null, null, null, null)));
        assertThat(created.version()).isEqualTo(1);
        assertThat(created.active()).isTrue();
        WorkflowDefinitionEntity e = new WorkflowDefinitionEntity();
        e.setVersion(1);
        when(repo.findByIdAndTenantId(3L, "default")).thenReturn(Optional.of(e));
        assertThat(service.update("default", 3L, req(new WorkflowStepDto("m", "X", null, null, null, null)))
                .version()).isEqualTo(2);
    }

    @Test
    void invalidStepsAreRejected() {
        assertThatThrownBy(() -> service.create("default", req(
                new WorkflowStepDto("a", "R", null, null, null, null),
                new WorkflowStepDto("a", "R", null, null, null, null)))).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.create("default", req(
                new WorkflowStepDto("a", "R", "u1", null, null, null)))).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.create("default", req(
                new WorkflowStepDto("a", null, null, null, null, null)))).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.create("default", req(
                new WorkflowStepDto("a", "R", null, null, "zzz", null)))).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.create("default", req(
                new WorkflowStepDto("END", "R", null, null, null, null)))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteWithInstancesIsRefused() {
        when(repo.findByIdAndTenantId(3L, "default")).thenReturn(Optional.of(new WorkflowDefinitionEntity()));
        when(instances.existsByDefinitionId(3L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete("default", 3L)).isInstanceOf(BusinessRuleException.class);
        verify(repo, never()).delete(any());
    }
}
