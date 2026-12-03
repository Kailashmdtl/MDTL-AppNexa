package com.mdtl.appforge.datasource.controller;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.response.ConnectionTestResponse;
import com.mdtl.appforge.datasource.dto.response.DatasourceResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResultResponse;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.exception.EncryptionNotConfiguredException;
import com.mdtl.appforge.datasource.exception.GlobalExceptionHandler;
import com.mdtl.appforge.datasource.exception.ResourceNotFoundException;
import com.mdtl.appforge.datasource.service.DatasourceService;
import com.mdtl.appforge.datasource.service.QueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DatasourceControllerTest {

    private DatasourceService datasources;
    private QueryService queries;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        datasources = mock(DatasourceService.class);
        queries = mock(QueryService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DatasourceController(datasources), new QueryController(queries))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithMaskedSecret() throws Exception {
        when(datasources.create(eq("default"), any())).thenReturn(response(3L));

        mvc.perform(post("/api/v1/datasources").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"HR\",\"type\":\"SQLSERVER\",\"host\":\"db\",\"secret\":\"pw\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/datasources/3"))
                .andExpect(jsonPath("$.secret").value("******"))
                .andExpect(jsonPath("$.hasSecret").value(true));
    }

    @Test
    void createWithoutNameOrTypeIs400() throws Exception {
        mvc.perform(post("/api/v1/datasources").contentType(MediaType.APPLICATION_JSON).content("{\"port\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.type").exists())
                .andExpect(jsonPath("$.fieldErrors.port").exists());
    }

    @Test
    void missingEncryptionKeyIs503WithClearMessage() throws Exception {
        when(datasources.create(eq("default"), any()))
                .thenThrow(new EncryptionNotConfiguredException("APPFORGE_ENCRYPTION_KEY is not set"));
        mvc.perform(post("/api/v1/datasources").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"HR\",\"type\":\"SQLSERVER\",\"host\":\"db\",\"secret\":\"pw\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("APPFORGE_ENCRYPTION_KEY is not set"));
    }

    @Test
    void testConnectionAndTenantHeader() throws Exception {
        when(datasources.testConnection("t7", 3L)).thenReturn(new ConnectionTestResponse(true, "Connected", 12));
        mvc.perform(post("/api/v1/datasources/3/test").header("X-Tenant-Id", "t7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void missingDatasourceIs404() throws Exception {
        when(datasources.schema("default", 9L)).thenThrow(new ResourceNotFoundException("Datasource", 9L));
        mvc.perform(get("/api/v1/datasources/9/schema"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Datasource not found: 9"));
    }

    @Test
    void executeReturnsColumnsAndRows() throws Exception {
        when(queries.execute(eq("default"), eq(4L), argThat(r -> r != null && "5".equals(String.valueOf(r.params().get("id"))))))
                .thenReturn(new QueryResultResponse(List.of("ID"), List.of(Map.of("ID", 5)), 1, 3, false));
        mvc.perform(post("/api/v1/queries/4/execute").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"params\":{\"id\":5}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0]").value("ID"))
                .andExpect(jsonPath("$.rows[0].ID").value(5))
                .andExpect(jsonPath("$.rowCount").value(1));
    }

    @Test
    void executeLimitAboveMaxIs400AndReadOnlyIs422() throws Exception {
        mvc.perform(post("/api/v1/queries/4/execute").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"limit\":20000}"))
                .andExpect(status().isBadRequest());
        when(queries.execute(eq("default"), eq(5L), any())).thenThrow(new BusinessRuleException("read-only"));
        mvc.perform(post("/api/v1/queries/5/execute").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void createQueryValidatesRequiredFields() throws Exception {
        mvc.perform(post("/api/v1/queries").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"q\",\"rest\":{\"method\":\"FETCH\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.datasourceId").exists())
                .andExpect(jsonPath("$.fieldErrors.applicationId").exists())
                .andExpect(jsonPath("$['fieldErrors']['rest.method']").exists());
    }

    private static DatasourceResponse response(Long id) {
        return new DatasourceResponse(id, "default", "HR", DatasourceType.SQLSERVER, "db", 1433, null, null, null,
                null, Map.of(), null, "******", true, false, "system", null, null, null);
    }
}
