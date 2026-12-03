package com.mdtl.appforge.workflow.service;

import com.mdtl.appforge.workflow.constants.Decision;
import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.dto.request.StartWorkflowRequest;
import com.mdtl.appforge.workflow.dto.request.WorkflowStepDto;
import com.mdtl.appforge.workflow.dto.response.WorkflowHistoryResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.entity.WorkflowDefinitionEntity;
import com.mdtl.appforge.workflow.entity.WorkflowInstanceEntity;
import com.mdtl.appforge.workflow.exception.BusinessRuleException;
import com.mdtl.appforge.workflow.exception.ForbiddenException;
import com.mdtl.appforge.workflow.expression.ExpressionEvaluator;
import com.mdtl.appforge.workflow.mapper.JsonSupport;
import com.mdtl.appforge.workflow.mapper.WorkflowMapper;
import com.mdtl.appforge.workflow.repository.WorkflowDefinitionRepository;
import com.mdtl.appforge.workflow.repository.WorkflowInstanceRepository;
import com.mdtl.appforge.workflow.security.Caller;
import com.mdtl.appforge.workflow.service.impl.WorkflowInstanceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkflowInstanceServiceImplTest {

    private final Caller requester = new Caller("emp1", Set.of("EMPLOYEE"));
    private final Caller manager = new Caller("m1", Set.of("MANAGER"));
    private final Caller director = new Caller("d1", Set.of("DIRECTOR"));
    private final Caller admin = new Caller("a1", Set.of("ADMIN"));

    private WorkflowDefinitionEntity def;
    private WorkflowInstanceServiceImpl service;
    private final AtomicReference<WorkflowInstanceEntity> stored = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        WorkflowInstanceRepository repo = mock(WorkflowInstanceRepository.class);
        WorkflowDefinitionRepository defs = mock(WorkflowDefinitionRepository.class);
        def = new WorkflowDefinitionEntity();
        def.setId(5L);
        def.setApplicationId(1L);
        def.setName("Leave");
        def.setVersion(3);
        steps(List.of(
                new WorkflowStepDto("manager", "MANAGER", null, null, null, null),
                new WorkflowStepDto("director", "DIRECTOR", null, "days > 5", null, "manager"),
                new WorkflowStepDto("hr", null, "hr1", null, null, "END")));
        when(defs.findByIdAndTenantId(5L, "default")).thenReturn(Optional.of(def));
        when(repo.save(any())).thenAnswer(inv -> {
            WorkflowInstanceEntity e = inv.getArgument(0);
            e.setId(10L);
            stored.set(e);
            return e;
        });
        when(repo.findByIdAndTenantId(10L, "default")).thenAnswer(inv -> Optional.ofNullable(stored.get()));
        service = new WorkflowInstanceServiceImpl(repo, defs, new WorkflowMapper(), new ExpressionEvaluator());
    }

    private void steps(List<WorkflowStepDto> s) {
        def.setStepsJson(JsonSupport.write(s));
    }

    private WorkflowInstanceResponse start(int days) {
        return service.start("default", new StartWorkflowRequest(5L, "leave-1", Map.of("days", days)), requester);
    }

    @Test
    void startEntersFirstStep() {
        WorkflowInstanceResponse r = start(10);
        assertThat(r.status()).isEqualTo(WorkflowStatus.RUNNING);
        assertThat(r.currentStep()).isEqualTo("manager");
        assertThat(r.approverRole()).isEqualTo("MANAGER");
        assertThat(r.definitionVersion()).isEqualTo(3);
        assertThat(r.startedBy()).isEqualTo("emp1");
        assertThat(r.history()).extracting(WorkflowHistoryResponse::decision).containsExactly(Decision.STARTED);
    }

    @Test
    void fullApprovalPath() {
        start(10);
        assertThat(service.approve("default", 10L, "ok", manager).currentStep()).isEqualTo("director");
        WorkflowInstanceResponse r = service.approve("default", 10L, null, director);
        assertThat(r.currentStep()).isEqualTo("hr");
        assertThat(r.approverUserId()).isEqualTo("hr1");
        r = service.approve("default", 10L, null, new Caller("hr1", Set.of()));
        assertThat(r.status()).isEqualTo(WorkflowStatus.APPROVED);
        assertThat(r.currentStep()).isNull();
        assertThat(r.completedAt()).isNotNull();
        assertThat(r.history()).extracting(WorkflowHistoryResponse::actor)
                .containsExactly("emp1", "m1", "d1", "hr1");
    }

    @Test
    void stepWithFalseConditionIsSkipped() {
        start(2);
        WorkflowInstanceResponse r = service.approve("default", 10L, null, manager);
        assertThat(r.currentStep()).isEqualTo("hr");
        assertThat(r.history()).extracting(WorkflowHistoryResponse::decision)
                .containsExactly(Decision.STARTED, Decision.APPROVED, Decision.SKIPPED);
    }

    @Test
    void rejectEndsByDefault() {
        start(10);
        WorkflowInstanceResponse r = service.reject("default", 10L, "no budget", manager);
        assertThat(r.status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(r.history().get(1).comment()).isEqualTo("no budget");
    }

    @Test
    void rejectCanSendBackToEarlierStep() {
        start(10);
        service.approve("default", 10L, null, manager);
        WorkflowInstanceResponse r = service.reject("default", 10L, "redo", director);
        assertThat(r.status()).isEqualTo(WorkflowStatus.RUNNING);
        assertThat(r.currentStep()).isEqualTo("manager");
    }

    @Test
    void rejectNeedsComment() {
        start(10);
        assertThatThrownBy(() -> service.reject("default", 10L, " ", manager))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void onlyCurrentApproverOrAdminMayDecide() {
        start(10);
        assertThatThrownBy(() -> service.approve("default", 10L, null, director))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.approve("default", 10L, null, requester))
                .isInstanceOf(ForbiddenException.class);
        assertThat(service.approve("default", 10L, null, admin).currentStep()).isEqualTo("director");
    }

    @Test
    void cancelByStarterOrAdminOnly() {
        start(10);
        assertThatThrownBy(() -> service.cancel("default", 10L, null, manager))
                .isInstanceOf(ForbiddenException.class);
        WorkflowInstanceResponse r = service.cancel("default", 10L, "changed my mind", requester);
        assertThat(r.status()).isEqualTo(WorkflowStatus.CANCELLED);
    }

    @Test
    void finishedInstanceCannotChange() {
        start(10);
        service.reject("default", 10L, "no", manager);
        assertThatThrownBy(() -> service.approve("default", 10L, null, admin))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("REJECTED");
        assertThatThrownBy(() -> service.cancel("default", 10L, null, admin))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void inactiveDefinitionCannotStart() {
        def.setActive(false);
        assertThatThrownBy(() -> start(1)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void allStepsSkippedMeansApproved() {
        steps(List.of(new WorkflowStepDto("only", "MANAGER", null, "days > 100", null, null)));
        assertThat(start(1).status()).isEqualTo(WorkflowStatus.APPROVED);
    }

    @Test
    void skipLoopIsDetected() {
        steps(List.of(
                new WorkflowStepDto("a", "X", null, "false", "b", null),
                new WorkflowStepDto("b", "X", null, "false", "a", null)));
        assertThatThrownBy(() -> start(1)).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("loop");
    }

    @Test
    void runningInstanceKeepsItsStepSnapshot() {
        start(10);
        steps(List.of(new WorkflowStepDto("other", "X", null, null, null, null)));
        assertThat(service.approve("default", 10L, null, manager).currentStep()).isEqualTo("director");
    }
}
