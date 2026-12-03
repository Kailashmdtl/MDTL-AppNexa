package com.mdtl.appforge.application.controller;

import com.mdtl.appforge.application.constants.AppEnvironment;
import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.dto.response.ApplicationResponse;
import com.mdtl.appforge.application.dto.response.PageResponse;
import com.mdtl.appforge.application.exception.GlobalExceptionHandler;
import com.mdtl.appforge.application.exception.ResourceNotFoundException;
import com.mdtl.appforge.application.service.ApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApplicationControllerTest {

    private ApplicationService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(ApplicationService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new ApplicationController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(eq("default"), any())).thenReturn(response(7L));

        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"CRM\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/applications/7"))
                .andExpect(jsonPath("$.slug").value("crm"));
    }

    @Test
    void createWithoutNameIs400WithFieldError() throws Exception {
        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"Bad Slug\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.slug").exists());
    }

    @Test
    void missingIs404() throws Exception {
        when(service.get("t9", 5L)).thenThrow(new ResourceNotFoundException("Application", 5L));
        mvc.perform(get("/api/v1/applications/5").header("X-Tenant-Id", "t9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Application not found: 5"));
    }

    @Test
    void listPassesFolderFilter() throws Exception {
        when(service.search(eq("default"), any(), eq("Finance"), any(), any()))
                .thenReturn(new PageResponse<>(List.of(response(1L)), 0, 20, 1, 1));
        mvc.perform(get("/api/v1/applications").param("folder", "Finance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].folder").value("My applications"))
                .andExpect(jsonPath("$.content[0].environment").value("DEVELOPMENT"));
    }

    @Test
    void duplicateReturns201() throws Exception {
        when(service.duplicate("default", 1L)).thenReturn(response(9L));
        mvc.perform(post("/api/v1/applications/1/duplicate"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/applications/9"));
    }

    @Test
    void patchRequirements() throws Exception {
        when(service.updateRequirements("default", 1L, "Need SSO")).thenReturn(response(1L));
        mvc.perform(patch("/api/v1/applications/1/requirements").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requirements\":\"Need SSO\"}"))
                .andExpect(status().isOk());
        verify(service).updateRequirements("default", 1L, "Need SSO");
    }

    @Test
    void invalidEnvironmentIs400() throws Exception {
        mvc.perform(post("/api/v1/applications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"CRM\",\"environment\":\"STAGING\"}"))
                .andExpect(status().isBadRequest());
    }

    private static ApplicationResponse response(Long id) {
        return new ApplicationResponse(id, "default", "CRM", "crm", null, null, null, "system",
                ApplicationStatus.DRAFT, 1, null, "system", null, null, null, "Custom", null,
                AppEnvironment.DEVELOPMENT, "My applications", null, null, null);
    }
}
