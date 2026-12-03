package com.mdtl.appforge.designer.controller;

import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.dto.response.PageExportResponse;
import com.mdtl.appforge.designer.exception.GlobalExceptionHandler;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.service.PageService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PageControllerTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private PageService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(PageService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new PageController(service), new DesignerCatalogController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithLocationAndLayoutJson() throws Exception {
        when(service.create(eq("default"), any())).thenReturn(response(7L));

        mvc.perform(post("/api/v1/pages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":5,\"name\":\"Home\",\"layout\":{\"id\":\"root\",\"type\":\"container\"}}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/pages/7"))
                .andExpect(jsonPath("$.layout.type").value("container"))
                .andExpect(jsonPath("$.currentVersion").value(1));
    }

    @Test
    void createValidatesRequest() throws Exception {
        mvc.perform(post("/api/v1/pages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"Bad Slug\",\"routePath\":\"no-slash\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.applicationId").exists())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.slug").exists())
                .andExpect(jsonPath("$.fieldErrors.routePath").exists());
    }

    @Test
    void invalidLayoutIs400WithPaths() throws Exception {
        when(service.update(eq("t1"), eq(7L), any())).thenThrow(new InvalidDesignException("Page layout is invalid",
                Map.of("layout.type", "is required")));
        mvc.perform(put("/api/v1/pages/7").header("X-Tenant-Id", "t1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Home\",\"layout\":{}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['layout.type']").value("is required"));
    }

    @Test
    void listByApplication() throws Exception {
        when(service.listByApplication("default", 5L)).thenReturn(List.of(response(1L), response(2L)));
        mvc.perform(get("/api/v1/pages").param("applicationId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void restoreAndExport() throws Exception {
        when(service.restore("default", 7L, 2)).thenReturn(response(7L));
        when(service.export("default", 7L)).thenReturn(new PageExportResponse("<div></div>", ""));
        mvc.perform(post("/api/v1/pages/7/versions/2/restore")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/pages/7/export"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.html").value("<div></div>"));
    }

    @Test
    void missingIs404() throws Exception {
        when(service.get("t9", 5L)).thenThrow(new ResourceNotFoundException("Page", 5L));
        mvc.perform(get("/api/v1/pages/5").header("X-Tenant-Id", "t9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Page not found: 5"));
    }

    @Test
    void componentCatalog() throws Exception {
        mvc.perform(get("/api/v1/designer/components"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(26))
                .andExpect(jsonPath("$[2].type").value("heading"))
                .andExpect(jsonPath("$[2].defaultProps.level").value(2));
        mvc.perform(get("/api/v1/designer/form-components"))
                .andExpect(jsonPath("$[0]").value("textfield"));
    }

    private DesignPageResponse response(Long id) {
        return new DesignPageResponse(id, "default", 5L, "Home", "home", "/home", 0, true,
                json.readTree("{\"id\":\"root\",\"type\":\"container\",\"children\":[]}"), null, null, 1,
                "system", null, null, null, null, "STATIC", null, null);
    }
}
