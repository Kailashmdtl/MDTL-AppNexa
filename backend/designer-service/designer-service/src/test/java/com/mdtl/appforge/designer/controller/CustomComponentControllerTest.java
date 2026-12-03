package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.dto.response.CustomComponentResponse;
import com.mdtl.appforge.designer.dto.response.PageResponse;
import com.mdtl.appforge.designer.exception.GlobalExceptionHandler;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.service.CustomComponentService;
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
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CustomComponentControllerTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private CustomComponentService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(CustomComponentService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new CustomComponentController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.create(eq("default"), any())).thenReturn(response(5L));
        mvc.perform(post("/api/v1/designer/custom-components").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Header\",\"type\":\"section\",\"definition\":{\"type\":\"container\"}}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/designer/custom-components/5"))
                .andExpect(jsonPath("$.definition.type").value("container"));
    }

    @Test
    void missingFieldsAre400() throws Exception {
        mvc.perform(post("/api/v1/designer/custom-components").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.type").exists())
                .andExpect(jsonPath("$.fieldErrors.definition").exists());
    }

    @Test
    void listGetUpdateDelete() throws Exception {
        when(service.search(eq("default"), eq("head"), any()))
                .thenReturn(new PageResponse<>(List.of(response(5L)), 0, 20, 1, 1));
        when(service.get("default", 5L)).thenReturn(response(5L));
        when(service.update(eq("default"), eq(5L), any())).thenReturn(response(5L));
        when(service.get("default", 6L)).thenThrow(new ResourceNotFoundException("Custom component", 6L));

        mvc.perform(get("/api/v1/designer/custom-components").param("search", "head"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Header"));
        mvc.perform(get("/api/v1/designer/custom-components/5")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/designer/custom-components/6")).andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/designer/custom-components/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Header\",\"type\":\"section\",\"definition\":{}}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/designer/custom-components/5")).andExpect(status().isNoContent());
        verify(service).delete("default", 5L);
    }

    private CustomComponentResponse response(Long id) {
        return new CustomComponentResponse(id, "default", "Header", "section",
                json.readTree("{\"type\":\"container\"}"), "u1", null, null);
    }
}
