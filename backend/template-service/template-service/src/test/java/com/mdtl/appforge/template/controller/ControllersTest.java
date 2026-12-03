package com.mdtl.appforge.template.controller;

import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.dto.response.EntityModelResponse;
import com.mdtl.appforge.template.dto.response.GeneratedFile;
import com.mdtl.appforge.template.dto.response.GenerationPreviewResponse;
import com.mdtl.appforge.template.dto.response.InstantiatedTemplateResponse;
import com.mdtl.appforge.template.exception.GlobalExceptionHandler;
import com.mdtl.appforge.template.exception.ResourceNotFoundException;
import com.mdtl.appforge.template.mapper.JsonSupport;
import com.mdtl.appforge.template.service.EntityModelService;
import com.mdtl.appforge.template.service.GeneratorService;
import com.mdtl.appforge.template.service.TemplateService;
import com.mdtl.appforge.template.service.jdl.JdlParseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ControllersTest {

    private TemplateService templates;
    private EntityModelService models;
    private GeneratorService generator;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        templates = mock(TemplateService.class);
        models = mock(EntityModelService.class);
        generator = mock(GeneratorService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new TemplateController(templates),
                        new EntityModelController(models), new GeneratorController(generator))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void instantiateReturnsReplacedContent() throws Exception {
        when(templates.instantiate("t1", 4L, Map.of("title", "Hi"))).thenReturn(new InstantiatedTemplateResponse(4L,
                "Login Page", TemplateCategory.PAGE, JsonSupport.readTree("{\"title\":\"Hi\"}"), List.of()));
        mvc.perform(post("/api/v1/templates/4/instantiate").header("X-Tenant-Id", "t1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"values\":{\"title\":\"Hi\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.title").value("Hi"));
    }

    @Test
    void createTemplateWithoutContentIs400() throws Exception {
        mvc.perform(post("/api/v1/templates").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"PAGE\",\"name\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.content").exists());
    }

    @Test
    void missingTemplateIs404() throws Exception {
        when(templates.get("default", 9L)).thenThrow(new ResourceNotFoundException("Template", 9L));
        mvc.perform(get("/api/v1/templates/9")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Template not found: 9"));
    }

    @Test
    void importJdlReturns201() throws Exception {
        when(models.importJdl(eq("default"), eq(3L), any())).thenReturn(List.of(new EntityModelResponse(1L,
                "default", 3L, "Employee", "employee", null, List.of(), List.of(), null, null, null, null)));
        mvc.perform(post("/api/v1/entity-models/import-jdl").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":3,\"jdl\":\"entity Employee\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].name").value("Employee"));
    }

    @Test
    void jdlErrorIs400WithLine() throws Exception {
        when(models.importJdl(eq("default"), eq(3L), any())).thenThrow(new JdlParseException(2, "bad"));
        mvc.perform(post("/api/v1/entity-models/import-jdl").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":3,\"jdl\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.error1").value("Line 2: bad"));
    }

    @Test
    void entityModelWithoutApplicationIs400() throws Exception {
        mvc.perform(post("/api/v1/entity-models").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Employee\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.applicationId").exists());
    }

    @Test
    void previewAndDownload() throws Exception {
        when(generator.preview("default", 5L)).thenReturn(new GenerationPreviewResponse(5L, List.of("Employee"), 1,
                List.of(new GeneratedFile("README.md", "doc", "# x"))));
        mvc.perform(get("/api/v1/generator/apps/5/preview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files[0].path").value("README.md"));

        when(generator.download("default", 5L)).thenReturn(new byte[]{80, 75, 3, 4});
        mvc.perform(get("/api/v1/generator/apps/5/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("app-5-generated.zip")));
    }
}
