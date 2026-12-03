package com.mdtl.appforge.runtime.controller;

import com.mdtl.appforge.runtime.constants.DeploymentEnvironment;
import com.mdtl.appforge.runtime.dto.request.DeployRequest;
import com.mdtl.appforge.runtime.dto.response.DeploymentResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.exception.GlobalExceptionHandler;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.exception.RuleValidationException;
import com.mdtl.appforge.runtime.service.DeploymentService;
import com.mdtl.appforge.runtime.service.QueryProxyService;
import com.mdtl.appforge.runtime.service.RecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RuntimeControllersTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private DeploymentService deployments;
    private RecordService records;
    private QueryProxyService queries;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        deployments = mock(DeploymentService.class);
        records = mock(RecordService.class);
        queries = mock(QueryProxyService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DeploymentController(deployments),
                        new RecordController(records), new QueryProxyController(queries))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void deployReturns201WithLocation() throws Exception {
        when(deployments.deploy("default", 5L, null)).thenReturn(new DeploymentResponse(10L, "default", 5L, "crm", 1,
                1, true, "u1", null, json.readTree("{\"pages\":[]}"), null, DeploymentEnvironment.DEVELOPMENT, null));
        mvc.perform(post("/api/v1/runtime/apps/5/deployments"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/runtime/apps/5/deployments/10"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void deployAcceptsOptionalBody() throws Exception {
        DeployRequest body = new DeployRequest("Release 1", DeploymentEnvironment.PRODUCTION, "first go-live");
        when(deployments.deploy("default", 5L, body)).thenReturn(new DeploymentResponse(11L, "default", 5L, "crm", 2,
                1, true, "u1", null, null, "Release 1", DeploymentEnvironment.PRODUCTION, "first go-live"));
        mvc.perform(post("/api/v1/runtime/apps/5/deployments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Release 1\",\"environment\":\"PRODUCTION\",\"notes\":\"first go-live\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Release 1"))
                .andExpect(jsonPath("$.environment").value("PRODUCTION"))
                .andExpect(jsonPath("$.notes").value("first go-live"));
    }

    @Test
    void deployWithInvalidEnvironmentIs400() throws Exception {
        mvc.perform(post("/api/v1/runtime/apps/5/deployments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"environment\":\"STAGING\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bySlugMissingIs404() throws Exception {
        when(deployments.getActiveBySlug("t9", "crm"))
                .thenThrow(new ResourceNotFoundException("Active deployment for app", "crm"));
        mvc.perform(get("/api/v1/runtime/apps/by-slug/crm").header("X-Tenant-Id", "t9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createRecordReturns201() throws Exception {
        when(records.create(eq("default"), eq(5L), eq("leave"), any(), any())).thenReturn(new RecordResponse(3L,
                5L, "leave", Map.of("days", 2), 0, "u1", null, null, null, List.of()));
        mvc.perform(post("/api/v1/runtime/apps/5/collections/leave/records?trigger=ON_SUBMIT")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"data\":{\"days\":2}}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/runtime/apps/5/collections/leave/records/3"))
                .andExpect(jsonPath("$.data.days").value(2));
    }

    @Test
    void createWithoutDataIs400() throws Exception {
        mvc.perform(post("/api/v1/runtime/apps/5/collections/leave/records")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.data").exists());
    }

    @Test
    void ruleFailureIs422WithErrors() throws Exception {
        when(records.create(any(), any(), any(), any(), any()))
                .thenThrow(new RuleValidationException(Map.of("days", "max 10")));
        mvc.perform(post("/api/v1/runtime/apps/5/collections/leave/records")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"data\":{\"days\":30}}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.days").value("max 10"));
    }

    @Test
    void runQueryIsProxied() throws Exception {
        when(queries.run("default", 5L, 9L, Map.of("id", 1)))
                .thenReturn(json.readTree("{\"rowCount\":1,\"rows\":[]}"));
        mvc.perform(post("/api/v1/runtime/apps/5/queries/9/run")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"params\":{\"id\":1}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rowCount").value(1));
    }
}
