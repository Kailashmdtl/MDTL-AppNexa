package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.constants.FormDisplay;
import com.mdtl.appforge.designer.dto.response.FormResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse.FieldError;
import com.mdtl.appforge.designer.exception.GlobalExceptionHandler;
import com.mdtl.appforge.designer.service.FormService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FormControllerTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private FormService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(FormService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new FormController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201() throws Exception {
        when(service.create(eq("default"), any())).thenReturn(new FormResponse(4L, "default", 3L, "Leave",
                FormDisplay.WIZARD, json.readTree("{\"components\":[]}"), "system", null, null, null));
        mvc.perform(post("/api/v1/forms").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":3,\"name\":\"Leave\",\"display\":\"WIZARD\",\"schema\":{\"components\":[]}}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/forms/4"))
                .andExpect(jsonPath("$.display").value("WIZARD"));
    }

    @Test
    void createWithoutSchemaIs400() throws Exception {
        mvc.perform(post("/api/v1/forms").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":3,\"name\":\"Leave\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.schema").exists());
    }

    @Test
    void validateSubmissionReturnsFieldErrors() throws Exception {
        when(service.validateSubmission(eq("default"), eq(4L), any())).thenReturn(new SubmissionValidationResponse(
                false, List.of(new FieldError("name", "required", "Name is required"))));
        mvc.perform(post("/api/v1/forms/4/validate-submission").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"data\":{}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].rule").value("required"));
    }
}
