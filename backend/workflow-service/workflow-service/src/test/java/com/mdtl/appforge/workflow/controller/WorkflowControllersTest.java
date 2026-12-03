package com.mdtl.appforge.workflow.controller;

import com.mdtl.appforge.workflow.constants.WorkflowStatus;
import com.mdtl.appforge.workflow.dto.response.PageResponse;
import com.mdtl.appforge.workflow.dto.response.RuleEvaluationResponse;
import com.mdtl.appforge.workflow.dto.response.WorkflowInstanceResponse;
import com.mdtl.appforge.workflow.exception.ForbiddenException;
import com.mdtl.appforge.workflow.exception.GlobalExceptionHandler;
import com.mdtl.appforge.workflow.exception.ResourceNotFoundException;
import com.mdtl.appforge.workflow.security.Caller;
import com.mdtl.appforge.workflow.security.CurrentUser;
import com.mdtl.appforge.workflow.service.RuleService;
import com.mdtl.appforge.workflow.service.WorkflowDefinitionService;
import com.mdtl.appforge.workflow.service.WorkflowInstanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WorkflowControllersTest {

    private RuleService rules;
    private WorkflowDefinitionService definitions;
    private WorkflowInstanceService instances;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        rules = mock(RuleService.class);
        definitions = mock(WorkflowDefinitionService.class);
        instances = mock(WorkflowInstanceService.class);
        CurrentUser currentUser = new CurrentUser();
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new RuleController(rules, currentUser),
                        new WorkflowDefinitionController(definitions),
                        new WorkflowInstanceController(instances, currentUser))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void evaluateReturnsResult() throws Exception {
        when(rules.evaluate(eq("t1"), any(), any())).thenReturn(new RuleEvaluationResponse(true, List.of(),
                Map.of("x", 1), List.of(), List.of(4L)));
        mvc.perform(post("/api/v1/rules/evaluate").header("X-Tenant-Id", "t1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":1,\"trigger\":\"ON_SUBMIT\",\"key\":\"leave\",\"data\":{\"a\":1}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.updatedData.x").value(1));
    }

    @Test
    void evaluateWithUnknownTriggerIs400() throws Exception {
        mvc.perform(post("/api/v1/rules/evaluate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":1,\"trigger\":\"NOPE\",\"key\":\"leave\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createRuleWithBadConditionIs400() throws Exception {
        mvc.perform(post("/api/v1/rules").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":1,\"name\":\"r\",\"trigger\":\"ON_SUBMIT\",\"key\":\"k\","
                                + "\"condition\":\"T(java.lang.Runtime).exec('x')\","
                                + "\"actions\":[{\"type\":\"VALIDATE_FAIL\",\"message\":\"m\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.condition").exists());
        verifyNoInteractions(rules);
    }

    @Test
    void createRuleWithoutActionsIs400() throws Exception {
        mvc.perform(post("/api/v1/rules").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":1,\"name\":\"r\",\"trigger\":\"ON_SUBMIT\",\"key\":\"k\",\"actions\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.actions").exists());
    }

    @Test
    void rejectWithoutCommentIs400() throws Exception {
        mvc.perform(post("/api/v1/workflow-instances/3/reject").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.comment").exists());
        verifyNoInteractions(instances);
    }

    @Test
    void approveUsesQueryCallerWhenSecurityDisabled() throws Exception {
        when(instances.approve(eq("default"), eq(3L), eq("ok"), any())).thenReturn(instance());
        mvc.perform(post("/api/v1/workflow-instances/3/approve?userId=m1&roles=MANAGER,ROLE_HR")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":\"ok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUNNING"));
        verify(instances).approve("default", 3L, "ok", new Caller("m1", Set.of("MANAGER", "HR")));
    }

    @Test
    void approveByWrongUserIs403() throws Exception {
        when(instances.approve(any(), any(), any(), any())).thenThrow(new ForbiddenException("not you"));
        mvc.perform(post("/api/v1/workflow-instances/3/approve?userId=x"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("not you"));
    }

    @Test
    void myTasks() throws Exception {
        when(instances.pendingTasks(eq("default"), eq(new Caller("m1", Set.of("MANAGER"))), any()))
                .thenReturn(new PageResponse<>(List.of(instance()), 0, 20, 1, 1));
        mvc.perform(get("/api/v1/workflow-instances/tasks/my?userId=m1&roles=MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].currentStep").value("manager"));
    }

    @Test
    void startReturns201() throws Exception {
        when(instances.start(eq("default"), any(), any())).thenReturn(instance());
        mvc.perform(post("/api/v1/workflow-instances").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"definitionId\":5,\"recordRef\":\"leave-1\",\"data\":{\"days\":3}}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/workflow-instances/10"));
    }

    @Test
    void missingDefinitionIs404() throws Exception {
        when(definitions.get("default", 9L)).thenThrow(new ResourceNotFoundException("Workflow definition", 9L));
        mvc.perform(get("/api/v1/workflows/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Workflow definition not found: 9"));
    }

    @Test
    void createDefinitionWithoutStepsIs400() throws Exception {
        mvc.perform(post("/api/v1/workflows").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":1,\"name\":\"Leave\",\"steps\":[]}"))
                .andExpect(status().isBadRequest());
    }

    private static WorkflowInstanceResponse instance() {
        return new WorkflowInstanceResponse(10L, "default", 5L, 1, 1L, "leave-1", Map.of(), WorkflowStatus.RUNNING,
                "manager", "MANAGER", null, "emp1", null, null, List.of());
    }
}
