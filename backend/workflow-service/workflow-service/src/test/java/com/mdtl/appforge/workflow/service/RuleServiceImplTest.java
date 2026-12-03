package com.mdtl.appforge.workflow.service;

import com.mdtl.appforge.workflow.client.IntegrationServiceClient;
import com.mdtl.appforge.workflow.constants.ActionType;
import com.mdtl.appforge.workflow.constants.RuleTrigger;
import com.mdtl.appforge.workflow.dto.request.EvaluateRulesRequest;
import com.mdtl.appforge.workflow.dto.request.ExpressionCheckRequest;
import com.mdtl.appforge.workflow.dto.request.RuleActionDto;
import com.mdtl.appforge.workflow.dto.request.RuleRequest;
import com.mdtl.appforge.workflow.dto.response.ActionToRun;
import com.mdtl.appforge.workflow.dto.response.RuleEvaluationResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.entity.RuleEntity;
import com.mdtl.appforge.workflow.exception.BusinessRuleException;
import com.mdtl.appforge.workflow.expression.ExpressionEvaluator;
import com.mdtl.appforge.workflow.mapper.JsonSupport;
import com.mdtl.appforge.workflow.mapper.RuleMapper;
import com.mdtl.appforge.workflow.repository.RuleRepository;
import com.mdtl.appforge.workflow.security.Caller;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.impl.RuleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RuleServiceImplTest {

    private RuleRepository repository;
    private IntegrationServiceClient integration;
    private WorkflowInstanceService workflows;
    private RuleServiceImpl service;
    private final List<RuleEntity> rules = new ArrayList<>();
    private final Caller caller = new Caller("u1", Set.of("MANAGER"));

    @BeforeEach
    void setUp() {
        repository = mock(RuleRepository.class);
        integration = mock(IntegrationServiceClient.class);
        workflows = mock(WorkflowInstanceService.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repository.findByTenantIdAndApplicationIdAndTriggerAndEntityKeyAndEnabledTrueOrderByPriorityAscIdAsc(
                "default", 1L, RuleTrigger.ON_SUBMIT, "leave")).thenReturn(rules);
        service = new RuleServiceImpl(repository, new RuleMapper(), new ExpressionEvaluator(), currentUser,
                integration, workflows);
    }

    private RuleEntity rule(long id, String condition, RuleActionDto... actions) {
        RuleEntity r = new RuleEntity();
        r.setId(id);
        r.setName("rule" + id);
        r.setCondition(condition);
        r.setActionsJson(JsonSupport.write(Arrays.asList(actions)));
        rules.add(r);
        return r;
    }

    private RuleEvaluationResponse eval(Map<String, Object> data, boolean execute) {
        return service.evaluate("default",
                new EvaluateRulesRequest(1L, RuleTrigger.ON_SUBMIT, "leave", data, execute), caller);
    }

    private static Map<String, Object> data(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    void validateFailMakesResultInvalid() {
        rule(1, "days > 10", new RuleActionDto(ActionType.VALIDATE_FAIL, "days", null, "Max 10 days", null));
        RuleEvaluationResponse r = eval(data("days", 12), false);
        assertThat(r.valid()).isFalse();
        assertThat(r.errors()).singleElement().satisfies(e -> {
            assertThat(e.message()).isEqualTo("Max 10 days");
            assertThat(e.field()).isEqualTo("days");
        });
        assertThat(eval(data("days", 3), false).valid()).isTrue();
    }

    @Test
    void setFieldIsVisibleToLaterRulesInPriorityOrder() {
        rule(1, "amount > 1000", new RuleActionDto(ActionType.SET_FIELD, "level", "HIGH", null, null));
        rule(2, "level == 'HIGH'", new RuleActionDto(ActionType.SET_FIELD, "meta.flag", true, null, null));
        RuleEvaluationResponse r = eval(data("amount", 5000), false);
        assertThat(r.updatedData()).containsEntry("level", "HIGH");
        assertThat(r.updatedData().get("meta")).isEqualTo(Map.of("flag", true));
        assertThat(r.matchedRuleIds()).containsExactly(1L, 2L);
    }

    @Test
    void setFieldWithExpression() {
        rule(1, null, new RuleActionDto(ActionType.SET_FIELD, "code", null, null,
                Map.of("expression", "upper(name)")));
        assertThat(eval(data("name", "abc"), false).updatedData()).containsEntry("code", "ABC");
    }

    @Test
    void userContextIsAvailable() {
        rule(1, "user.role == 'MANAGER' && user.id == 'u1'",
                new RuleActionDto(ActionType.SET_FIELD, "ok", true, null, null));
        assertThat(eval(data(), false).updatedData()).containsEntry("ok", true).doesNotContainKey("user");
    }

    @Test
    void sideEffectsArePendingWithoutExecute() {
        rule(1, null, new RuleActionDto(ActionType.SEND_EMAIL, null, null, null, Map.of("to", "a@b.c")));
        RuleEvaluationResponse r = eval(data(), false);
        assertThat(r.actionsToRun()).singleElement().extracting(ActionToRun::status).isEqualTo("PENDING");
        verifyNoInteractions(integration);
    }

    @Test
    void sideEffectsAreSkippedWhenInvalid() {
        rule(1, null, new RuleActionDto(ActionType.VALIDATE_FAIL, null, null, "no", null),
                new RuleActionDto(ActionType.CALL_WEBHOOK, null, null, null, Map.of("url", "http://x")));
        RuleEvaluationResponse r = eval(data(), true);
        assertThat(r.actionsToRun()).singleElement().extracting(ActionToRun::status).isEqualTo("SKIPPED");
        verifyNoInteractions(integration);
    }

    @Test
    void executeDispatchesEmailWebhookAndWorkflow() {
        rule(1, null,
                new RuleActionDto(ActionType.SEND_EMAIL, null, null, null, Map.of("to", "a@b.c")),
                new RuleActionDto(ActionType.CALL_WEBHOOK, null, null, null, Map.of("url", "http://x")),
                new RuleActionDto(ActionType.START_WORKFLOW, null, null, null,
                        Map.of("definitionId", 7, "recordRefField", "id")));
        when(workflows.start(eq("default"), any(), eq(caller))).thenReturn(new WorkflowInstanceResponse(
                99L, "default", 7L, 1, 1L, "r1", Map.of(), null, null, null, null, "u1", null, null, List.of()));
        RuleEvaluationResponse r = eval(data("id", "r1"), true);
        assertThat(r.actionsToRun()).extracting(ActionToRun::status)
                .containsExactly("DISPATCHED", "DISPATCHED", "DISPATCHED");
        assertThat(r.actionsToRun().get(2).detail()).isEqualTo("instanceId=99");
        assertThat(r.actionsToRun().get(1).detail()).isEqualTo("event=rule.1");
        verify(integration).sendEmail(eq("default"), argThat(m -> m.get("to").equals(List.of("a@b.c"))
                && ((Map<?, ?>) m.get("variables")).get("id").equals("r1")));
        verify(integration).publishEvent(eq("default"), argThat(m -> m.get("applicationId").equals(1L)
                && m.get("event").equals("rule.1")
                && ((Map<?, ?>) ((Map<?, ?>) m.get("payload")).get("data")).get("id").equals("r1")
                && ((Map<?, ?>) ((Map<?, ?>) m.get("payload")).get("config")).get("url").equals("http://x")));
    }

    @Test
    void webhookUsesConfiguredEventAndEmailNeedsRecipients() {
        rule(1, null,
                new RuleActionDto(ActionType.CALL_WEBHOOK, null, null, null, Map.of("event", "leave.big")),
                new RuleActionDto(ActionType.SEND_EMAIL, null, null, null, Map.of("subject", "s")),
                new RuleActionDto(ActionType.SEND_EMAIL, null, null, null, Map.of("to", "a@b.c, c@d.e")));
        RuleEvaluationResponse r = eval(data(), true);
        assertThat(r.actionsToRun()).extracting(ActionToRun::status)
                .containsExactly("DISPATCHED", "FAILED", "DISPATCHED");
        verify(integration).publishEvent(eq("default"), argThat(m -> m.get("event").equals("leave.big")));
        verify(integration).sendEmail(eq("default"), argThat(m -> m.get("to").equals(List.of("a@b.c", "c@d.e"))));
    }

    @Test
    void failedDispatchIsReportedNotThrown() {
        rule(1, null, new RuleActionDto(ActionType.SEND_EMAIL, null, null, null, Map.of("to", "a@b.c")));
        doThrow(new IllegalStateException("down")).when(integration).sendEmail(any(), anyMap());
        assertThat(eval(data(), true).actionsToRun()).singleElement()
                .extracting(ActionToRun::status).isEqualTo("FAILED");
    }

    @Test
    void brokenConditionIsReportedAsError() {
        rule(1, "tags > 1", new RuleActionDto(ActionType.SET_FIELD, "x", 1, null, null));
        RuleEvaluationResponse r = eval(data("tags", List.of("a")), false);
        assertThat(r.valid()).isFalse();
        assertThat(r.errors().get(0).message()).contains("could not be evaluated");
    }

    @Test
    void inputDataIsNotMutated() {
        rule(1, null, new RuleActionDto(ActionType.SET_FIELD, "x", 1, null, null));
        Map<String, Object> in = data("a", 1);
        eval(in, false);
        assertThat(in).doesNotContainKey("x");
    }

    @Test
    void createRejectsIncompleteActions() {
        RuleRequest bad = new RuleRequest(1L, "r", null, RuleTrigger.ON_SUBMIT, "leave", null,
                List.of(new RuleActionDto(ActionType.VALIDATE_FAIL, null, null, null, null)), null, null);
        assertThatThrownBy(() -> service.create("default", bad)).isInstanceOf(BusinessRuleException.class);
        RuleRequest noField = new RuleRequest(1L, "r", null, RuleTrigger.ON_SUBMIT, "leave", null,
                List.of(new RuleActionDto(ActionType.SET_FIELD, null, 1, null, null)), null, null);
        assertThatThrownBy(() -> service.create("default", noField)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createDefaultsPriorityAndEnabled() {
        RuleRequest ok = new RuleRequest(1L, " r ", null, RuleTrigger.ON_CREATE, "leave", "a > 1",
                List.of(new RuleActionDto(ActionType.SET_FIELD, "x", 1, null, null)), null, null);
        var res = service.create("t1", ok);
        assertThat(res.priority()).isEqualTo(100);
        assertThat(res.enabled()).isTrue();
        assertThat(res.name()).isEqualTo("r");
        assertThat(res.tenantId()).isEqualTo("t1");
        assertThat(res.actions()).hasSize(1);
    }

    @Test
    void checkExpression() {
        assertThat(service.check(new ExpressionCheckRequest("a + 1", Map.of()), caller).valid()).isFalse();
        var ok = service.check(new ExpressionCheckRequest("a > 1", Map.of("a", 2)), caller);
        assertThat(ok.valid()).isTrue();
        assertThat(ok.result()).isEqualTo(true);
    }
}
