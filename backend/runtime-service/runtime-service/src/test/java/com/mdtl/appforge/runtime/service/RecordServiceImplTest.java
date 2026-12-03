package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.client.WorkflowClient;
import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.dto.response.RuleEvaluationResult;
import com.mdtl.appforge.runtime.entity.RecordEntity;
import com.mdtl.appforge.runtime.exception.BusinessRuleException;
import com.mdtl.appforge.runtime.exception.RuleValidationException;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.RecordRepository;
import com.mdtl.appforge.runtime.security.CurrentUser;
import com.mdtl.appforge.runtime.service.impl.RecordServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RecordServiceImplTest {

    private RecordRepository repository;
    private WorkflowClient workflowClient;
    private CurrentUser currentUser;
    private RecordServiceImpl service;
    private final CollectionService collectionService = mock(CollectionService.class);

    @BeforeEach
    void setUp() {
        repository = mock(RecordRepository.class);
        workflowClient = mock(WorkflowClient.class);
        currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        service = newService(true);
    }

    private RecordServiceImpl newService(boolean rules) {
        return new RecordServiceImpl(repository, workflowClient, new RuntimeMapper(JsonMapper.builder().build()),
                currentUser, rules, collectionService);
    }

    @Test
    void createSavesUpdatedDataFromRules() {
        when(workflowClient.evaluate(eq("t1"), eq(5L), eq(RuleTrigger.ON_SUBMIT), eq("leave"), any()))
                .thenReturn(new RuleEvaluationResult(true, List.of(),
                        Map.of("days", 3, "status", "PENDING"), List.of("notify")));

        RecordResponse r = service.create("t1", 5L, "leave", new RecordRequest(Map.of("days", 3), null),
                RuleTrigger.ON_SUBMIT);

        assertThat(r.data()).containsEntry("status", "PENDING");
        assertThat(r.actionsToRun()).containsExactly("notify");
        assertThat(r.createdBy()).isEqualTo("u1");
    }

    @Test
    void invalidRulesRaise422ErrorsAndDoNotSave() {
        when(workflowClient.evaluate(any(), any(), any(), any(), any()))
                .thenReturn(new RuleEvaluationResult(false,
                        List.of(Map.of("field", "days", "message", "max 10"), "plain error"), null, null));

        assertThatThrownBy(() -> service.create("t1", 5L, "leave", new RecordRequest(Map.of("days", 30), null),
                null))
                .isInstanceOfSatisfying(RuleValidationException.class, ex -> assertThat(ex.getErrors())
                        .containsEntry("days", "max 10").containsEntry("rule[1]", "plain error"));
        verify(repository, never()).save(any());
    }

    @Test
    void rulesDisabledSkipsWorkflow() {
        RecordResponse r = newService(false).create("t1", 5L, "leave",
                new RecordRequest(Map.of("days", 2), null), null);
        assertThat(r.data()).containsEntry("days", 2);
        verifyNoInteractions(workflowClient);
    }

    @Test
    void updateUsesOnUpdateAndChecksVersion() {
        RecordEntity e = new RecordEntity();
        e.setId(1L);
        e.setApplicationId(5L);
        e.setCollectionKey("leave");
        e.setData("{\"days\":1}");
        when(repository.findByIdAndTenantIdAndApplicationIdAndCollectionKey(1L, "t1", 5L, "leave"))
                .thenReturn(Optional.of(e));
        when(workflowClient.evaluate(any(), any(), eq(RuleTrigger.ON_UPDATE), any(), any()))
                .thenReturn(new RuleEvaluationResult(true, null, null, null));

        RecordResponse r = service.update("t1", 5L, "leave", 1L, new RecordRequest(Map.of("days", 4), 0L));
        assertThat(r.data()).containsEntry("days", 4);

        assertThatThrownBy(() -> service.update("t1", 5L, "leave", 1L, new RecordRequest(Map.of(), 9L)))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void invalidCollectionKeyIsRejected() {
        assertThatThrownBy(() -> service.create("t1", 5L, "bad key!", new RecordRequest(Map.of(), null), null))
                .isInstanceOf(BusinessRuleException.class);
    }
}
