package com.mdtl.appforge.tenant.controller;

import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.dto.response.TenantResponse;
import com.mdtl.appforge.tenant.exception.BusinessRuleException;
import com.mdtl.appforge.tenant.exception.GlobalExceptionHandler;
import com.mdtl.appforge.tenant.exception.ResourceNotFoundException;
import com.mdtl.appforge.tenant.service.TenantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TenantControllerTest {

    private TenantService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(TenantService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new TenantController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(any())).thenReturn(response(5L, TenantStatus.ACTIVE));
        mvc.perform(post("/api/v1/tenants").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\",\"primaryColor\":\"#112233\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/tenants/5"))
                .andExpect(jsonPath("$.code").value("acme"));
    }

    @Test
    void invalidCreateIs400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/tenants").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"Bad Code\",\"primaryColor\":\"red\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.code").exists())
                .andExpect(jsonPath("$.fieldErrors.primaryColor").exists());
    }

    @Test
    void suspendReturnsSuspended() throws Exception {
        when(service.changeStatus(5L, TenantStatus.SUSPENDED)).thenReturn(response(5L, TenantStatus.SUSPENDED));
        mvc.perform(post("/api/v1/tenants/5/suspend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
    }

    @Test
    void businessRuleIs422() throws Exception {
        when(service.changeStatus(1L, TenantStatus.SUSPENDED))
                .thenThrow(new BusinessRuleException("The default tenant cannot be suspended"));
        mvc.perform(post("/api/v1/tenants/1/suspend")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void missingByCodeIs404() throws Exception {
        when(service.getByCode("nope")).thenThrow(new ResourceNotFoundException("Tenant", "nope"));
        mvc.perform(get("/api/v1/tenants/code/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Tenant not found: nope"));
    }

    private static TenantResponse response(Long id, TenantStatus status) {
        return new TenantResponse(id, "acme", "Acme", status, "FREE", "en-US", "UTC", null, "#112233",
                "system", null, null, null);
    }
}
