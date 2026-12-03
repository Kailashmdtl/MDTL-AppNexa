package com.mdtl.appforge.reporting.service.impl;

import com.mdtl.appforge.reporting.client.DatasourceServiceClient;
import com.mdtl.appforge.reporting.client.QueryResult;
import com.mdtl.appforge.reporting.constants.AggregateFunction;
import com.mdtl.appforge.reporting.dto.request.*;
import com.mdtl.appforge.reporting.dto.response.*;
import com.mdtl.appforge.reporting.entity.DashboardEntity;
import com.mdtl.appforge.reporting.entity.ReportEntity;
import com.mdtl.appforge.reporting.exception.BusinessRuleException;
import com.mdtl.appforge.reporting.exception.DuplicateResourceException;
import com.mdtl.appforge.reporting.exception.ResourceNotFoundException;
import com.mdtl.appforge.reporting.exception.UpstreamServiceException;
import com.mdtl.appforge.reporting.mapper.DashboardMapper;
import com.mdtl.appforge.reporting.mapper.ReportMapper;
import com.mdtl.appforge.reporting.repository.DashboardRepository;
import com.mdtl.appforge.reporting.repository.ReportRepository;
import com.mdtl.appforge.reporting.security.CurrentUser;
import com.mdtl.appforge.reporting.service.DashboardService;
import com.mdtl.appforge.reporting.service.ReportEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.*;

@Service
@Transactional
public class DashboardServiceImpl implements DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardServiceImpl.class);
    private static final int DEFAULT_TABLE_LIMIT = 100;
    private static final int DEFAULT_CHART_LIMIT = 50;

    private final DashboardRepository repository;
    private final ReportRepository reportRepository;
    private final DashboardMapper mapper;
    private final ReportMapper reportMapper;
    private final CurrentUser currentUser;
    private final DatasourceServiceClient datasourceClient;
    private final ReportEngine engine;

    public DashboardServiceImpl(DashboardRepository repository, ReportRepository reportRepository,
                                DashboardMapper mapper, ReportMapper reportMapper, CurrentUser currentUser,
                                DatasourceServiceClient datasourceClient, ReportEngine engine) {
        this.repository = repository;
        this.reportRepository = reportRepository;
        this.mapper = mapper;
        this.reportMapper = reportMapper;
        this.currentUser = currentUser;
        this.datasourceClient = datasourceClient;
        this.engine = engine;
    }

    @Override
    public DashboardResponse create(String tenantId, DashboardRequest request) {
        String name = request.name().trim();
        if (repository.existsByTenantIdAndApplicationIdAndName(tenantId, request.applicationId(), name)) {
            throw new DuplicateResourceException("A dashboard named '" + name + "' already exists in this application");
        }
        checkUniqueWidgetIds(request.layout());
        DashboardEntity e = mapper.toEntity(request);
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DashboardResponse> search(String tenantId, Long applicationId, String search,
                                                  Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, applicationId, term, pageable), mapper::toResponse);
    }

    @Override
    public DashboardResponse update(String tenantId, Long id, DashboardRequest request) {
        DashboardEntity e = find(tenantId, id);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndApplicationIdAndNameAndIdNot(tenantId, request.applicationId(), name, id)) {
            throw new DuplicateResourceException("A dashboard named '" + name + "' already exists in this application");
        }
        checkUniqueWidgetIds(request.layout());
        mapper.update(e, request);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardDataResponse data(String tenantId, Long id, Map<String, Object> params) {
        DashboardEntity e = find(tenantId, id);
        List<WidgetData> out = new ArrayList<>();
        for (WidgetConfig w : mapper.layout(e).widgetsOrEmpty()) {
            try {
                out.add(widgetData(tenantId, w, params));
            } catch (ResourceNotFoundException | BusinessRuleException | UpstreamServiceException ex) {
                out.add(WidgetData.failed(w.id(), w.type(), w.title(), ex.getMessage()));
            } catch (RuntimeException ex) {
                log.warn("Widget {} of dashboard {} failed", w.id(), id, ex);
                out.add(WidgetData.failed(w.id(), w.type(), w.title(), "Widget data could not be computed"));
            }
        }
        return new DashboardDataResponse(e.getId(), e.getName(), Instant.now(), out);
    }

    // ---------------------------------------------------------------- widget shaping

    private WidgetData widgetData(String tenantId, WidgetConfig w, Map<String, Object> dashboardParams) {
        Map<String, Object> params = new HashMap<>();
        ReportEntity report = null;
        ReportDefinition def = ReportDefinition.empty();
        if (w.reportId() != null) {
            report = reportRepository.findByIdAndTenantId(w.reportId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Report", w.reportId()));
            def = reportMapper.definition(report);
            params.putAll(reportMapper.defaultParams(report));
        }
        if (dashboardParams != null) {
            params.putAll(dashboardParams);
        }
        if (w.params() != null) {
            params.putAll(w.params());
        }
        Long queryId = report != null ? report.getQueryId() : w.queryId();
        QueryResult data = datasourceClient.execute(tenantId, queryId, params);
        List<Map<String, Object>> rows = engine.sort(engine.filter(data.rows(), def.filtersOrEmpty()),
                def.sortOrEmpty());

        return switch (w.type()) {
            case KPI -> kpi(w, rows);
            case BAR, LINE, PIE -> chart(w, rows);
            case TABLE -> table(w, report, def, data);
        };
    }

    private WidgetData kpi(WidgetConfig w, List<Map<String, Object>> rows) {
        String field = w.valueField() != null ? w.valueField()
                : w.seriesFields().isEmpty() ? null : w.seriesFields().get(0);
        AggregateFunction fn = w.aggregateOr(field == null ? AggregateFunction.COUNT : AggregateFunction.SUM);
        Object v = engine.aggregate(rows, field, fn);
        Double value = v instanceof Number n ? n.doubleValue() : null;
        return new WidgetData(w.id(), w.type(), w.title(), value, List.of(), List.of(), List.of(), List.of(), null);
    }

    /** Groups rows by labelField (first-seen order) and aggregates each value field per label. */
    private WidgetData chart(WidgetConfig w, List<Map<String, Object>> rows) {
        AggregateFunction fn = w.aggregateOr(AggregateFunction.SUM);
        Map<String, List<Map<String, Object>>> buckets = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            Object label = r.get(w.labelField());
            buckets.computeIfAbsent(label == null ? "(empty)" : ReportEngine.format(label, null),
                    k -> new ArrayList<>()).add(r);
        }
        int limit = w.limit() != null && w.limit() > 0 ? w.limit() : DEFAULT_CHART_LIMIT;
        List<String> labels = buckets.keySet().stream().limit(limit).toList();
        List<String> fields = w.seriesFields().isEmpty() ? Collections.singletonList(null) : w.seriesFields();
        List<ChartSeries> series = new ArrayList<>();
        for (String f : fields) {
            List<Double> values = new ArrayList<>();
            for (String label : labels) {
                Object v = engine.aggregate(buckets.get(label), f, fn);
                values.add(v instanceof Number n ? n.doubleValue() : null);
            }
            series.add(new ChartSeries(f == null ? fn.name().toLowerCase(Locale.ROOT) : f, values));
        }
        return new WidgetData(w.id(), w.type(), w.title(), null, labels, series, List.of(), List.of(), null);
    }

    private WidgetData table(WidgetConfig w, ReportEntity report, ReportDefinition def, QueryResult data) {
        ReportRunResponse run = engine.run(report == null ? null : report.getId(),
                report == null ? w.title() : report.getName(), def, data);
        List<Map<String, String>> rows = new ArrayList<>(run.rows());
        run.groups().forEach(g -> rows.addAll(g.rows()));
        int limit = w.limit() != null && w.limit() > 0 ? w.limit() : DEFAULT_TABLE_LIMIT;
        return new WidgetData(w.id(), w.type(), w.title(), null, List.of(), List.of(), run.columns(),
                rows.size() > limit ? rows.subList(0, limit) : rows, null);
    }

    private static void checkUniqueWidgetIds(DashboardLayout layout) {
        if (layout == null) {
            return;
        }
        Set<String> seen = new HashSet<>();
        for (WidgetConfig w : layout.widgetsOrEmpty()) {
            if (!seen.add(w.id())) {
                throw new BusinessRuleException("Duplicate widget id: " + w.id());
            }
        }
    }

    private DashboardEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Dashboard", id));
    }
}
