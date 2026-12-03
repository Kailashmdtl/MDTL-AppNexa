package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.client.DatasourceServiceClient;
import com.mdtl.appforge.reporting.client.QueryResult;
import com.mdtl.appforge.reporting.constants.AggregateFunction;
import com.mdtl.appforge.reporting.constants.FilterOperator;
import com.mdtl.appforge.reporting.constants.WidgetType;
import com.mdtl.appforge.reporting.dto.request.*;
import com.mdtl.appforge.reporting.dto.response.DashboardDataResponse;
import com.mdtl.appforge.reporting.dto.response.WidgetData;
import com.mdtl.appforge.reporting.entity.DashboardEntity;
import com.mdtl.appforge.reporting.entity.ReportEntity;
import com.mdtl.appforge.reporting.exception.BusinessRuleException;
import com.mdtl.appforge.reporting.exception.UpstreamServiceException;
import com.mdtl.appforge.reporting.mapper.DashboardMapper;
import com.mdtl.appforge.reporting.mapper.JsonCodec;
import com.mdtl.appforge.reporting.mapper.ReportMapper;
import com.mdtl.appforge.reporting.repository.DashboardRepository;
import com.mdtl.appforge.reporting.repository.ReportRepository;
import com.mdtl.appforge.reporting.security.CurrentUser;
import com.mdtl.appforge.reporting.service.impl.DashboardServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DashboardServiceImplTest {

    private DashboardRepository repository;
    private ReportRepository reportRepository;
    private DatasourceServiceClient client;
    private DashboardMapper mapper;
    private ReportMapper reportMapper;
    private DashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(DashboardRepository.class);
        reportRepository = mock(ReportRepository.class);
        client = mock(DatasourceServiceClient.class);
        JsonCodec json = new JsonCodec();
        mapper = new DashboardMapper(json);
        reportMapper = new ReportMapper(json);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new DashboardServiceImpl(repository, reportRepository, mapper, reportMapper, currentUser, client,
                new ReportEngine());
    }

    private static QueryResult sales() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(new LinkedHashMap<>(Map.of("region", "North", "amount", 10, "qty", 1)));
        rows.add(new LinkedHashMap<>(Map.of("region", "South", "amount", 5, "qty", 2)));
        rows.add(new LinkedHashMap<>(Map.of("region", "North", "amount", 20, "qty", 3)));
        return new QueryResult(List.of("region", "amount", "qty"), rows, 3);
    }

    private static WidgetConfig widget(String id, WidgetType type, Long reportId, Long queryId, String label,
                                       List<String> values, AggregateFunction fn) {
        return new WidgetConfig(id, type, id, 0, 0, 4, 3, reportId, queryId, Map.of("p", "w"), label, null, values,
                fn, null, null);
    }

    private void dashboard(WidgetConfig... widgets) {
        DashboardEntity e = mapper.toEntity(new DashboardRequest(1L, "Sales", null,
                new DashboardLayout(12, List.of(widgets))));
        e.setId(9L);
        e.setTenantId("t1");
        when(repository.findByIdAndTenantId(9L, "t1")).thenReturn(Optional.of(e));
    }

    @Test
    void shapesKpiChartAndTableWidgets() {
        ReportEntity report = reportMapper.toEntity(new ReportRequest(1L, "R", null, 77L, Map.of("p", "report"),
                null, List.of(new FilterConfig("amount", FilterOperator.GT, 5)), null, null));
        report.setId(3L);
        when(reportRepository.findByIdAndTenantId(3L, "t1")).thenReturn(Optional.of(report));
        when(client.execute(eq("t1"), anyLong(), anyMap())).thenReturn(sales());

        dashboard(widget("kpi", WidgetType.KPI, null, 5L, null, List.of("amount"), null),
                widget("bar", WidgetType.BAR, null, 5L, "region", List.of("amount", "qty"), null),
                widget("pie", WidgetType.PIE, null, 5L, "region", null, AggregateFunction.COUNT),
                widget("tbl", WidgetType.TABLE, 3L, null, null, null, null));

        DashboardDataResponse r = service.data("t1", 9L, Map.of("d", 1));

        WidgetData kpi = r.widgets().get(0);
        assertThat(kpi.value()).isEqualTo(35.0);
        WidgetData bar = r.widgets().get(1);
        assertThat(bar.labels()).containsExactly("North", "South");
        assertThat(bar.series()).extracting("name").containsExactly("amount", "qty");
        assertThat(bar.series().get(0).data()).containsExactly(30.0, 5.0);
        assertThat(bar.series().get(1).data()).containsExactly(4.0, 2.0);
        WidgetData pie = r.widgets().get(2);
        assertThat(pie.series().get(0).data()).containsExactly(2.0, 1.0);
        WidgetData tbl = r.widgets().get(3);
        assertThat(tbl.rows()).hasSize(2); // report filter amount > 5
        assertThat(tbl.columns()).extracting("field").containsExactly("region", "amount", "qty");
        verify(client).execute(eq("t1"), eq(77L), eq(Map.of("p", "w", "d", 1)));
    }

    @Test
    void failingWidgetDoesNotBreakOthers() {
        when(client.execute(eq("t1"), eq(1L), anyMap()))
                .thenThrow(new UpstreamServiceException("datasource-service failed", null));
        when(client.execute(eq("t1"), eq(2L), anyMap())).thenReturn(sales());
        dashboard(widget("a", WidgetType.KPI, null, 1L, null, null, null),
                widget("b", WidgetType.KPI, null, 2L, null, null, null));

        DashboardDataResponse r = service.data("t1", 9L, null);

        assertThat(r.widgets().get(0).error()).contains("datasource-service");
        assertThat(r.widgets().get(1).value()).isEqualTo(3.0); // COUNT of rows when no value field
    }

    @Test
    void duplicateWidgetIdsRejected() {
        WidgetConfig w = widget("x", WidgetType.KPI, null, 1L, null, null, null);
        assertThatThrownBy(() -> service.create("t1",
                new DashboardRequest(1L, "D", null, new DashboardLayout(12, List.of(w, w)))))
                .isInstanceOf(BusinessRuleException.class);
    }
}
