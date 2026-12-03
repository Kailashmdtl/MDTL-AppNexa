package com.mdtl.appforge.reporting.controller;

import com.mdtl.appforge.reporting.dto.response.AuditLogResponse;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import com.mdtl.appforge.reporting.exception.GlobalExceptionHandler;
import com.mdtl.appforge.reporting.exception.ResourceNotFoundException;
import com.mdtl.appforge.reporting.service.AuditService;
import com.mdtl.appforge.reporting.service.DashboardService;
import com.mdtl.appforge.reporting.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReportingControllersTest {

    private ReportService reports;
    private AuditService audit;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reports = mock(ReportService.class);
        audit = mock(AuditService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new ReportController(reports),
                        new DashboardController(mock(DashboardService.class)), new AuditController(audit))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void runReturnsTable() throws Exception {
        when(reports.run(eq("t1"), eq(4L), any())).thenReturn(new ReportRunResponse(4L, "Sales", List.of(),
                List.of(Map.of("a", "1")), List.of(), Map.of(), Map.of(), 1, 5));
        mvc.perform(post("/api/v1/reports/4/run").header("X-Tenant-Id", "t1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"params\":{\"x\":1}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rowCount").value(1))
                .andExpect(jsonPath("$.rows[0].a").value("1"));
    }

    @Test
    void exportReturnsAttachment() throws Exception {
        when(reports.export(eq("default"), eq(4L), any(), any())).thenReturn(
                new ReportService.ExportFile("Sales.csv", "text/csv; charset=UTF-8", "a,b\r\n".getBytes()));
        mvc.perform(get("/api/v1/reports/4/export").param("format", "CSV"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("Sales.csv")))
                .andExpect(content().bytes("a,b\r\n".getBytes()));
    }

    @Test
    void unknownExportFormatIs400() throws Exception {
        mvc.perform(get("/api/v1/reports/4/export").param("format", "docx"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("docx")));
    }

    @Test
    void createReportValidates() throws Exception {
        mvc.perform(post("/api/v1/reports").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.queryId").exists());
    }

    @Test
    void dashboardWidgetNeedsOneSource() throws Exception {
        String body = "{\"applicationId\":1,\"name\":\"D\",\"layout\":{\"widgets\":[{\"id\":\"w\",\"type\":\"BAR\"}]}}";
        mvc.perform(post("/api/v1/dashboards").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingReportIs404() throws Exception {
        when(reports.get("default", 5L)).thenThrow(new ResourceNotFoundException("Report", 5L));
        mvc.perform(get("/api/v1/reports/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Report not found: 5"));
    }

    @Test
    void auditPostIs201() throws Exception {
        when(audit.record(eq("t1"), any())).thenReturn(new AuditLogResponse(1L, "t1", "u1", "CREATE",
                "Application", "7", Map.of("k", "v"), "application-service", Instant.now(), Instant.now()));
        mvc.perform(post("/api/v1/audit").header("X-Tenant-Id", "t1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actor\":\"u1\",\"action\":\"CREATE\",\"entityType\":\"Application\","
                                + "\"entityId\":\"7\",\"details\":{\"k\":\"v\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.details.k").value("v"));
    }
}
