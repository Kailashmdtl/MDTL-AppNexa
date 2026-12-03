package com.mdtl.appforge.reporting.service.impl;

import com.mdtl.appforge.reporting.client.DatasourceServiceClient;
import com.mdtl.appforge.reporting.client.QueryResult;
import com.mdtl.appforge.reporting.constants.ExportFormat;
import com.mdtl.appforge.reporting.dto.request.ReportRequest;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import com.mdtl.appforge.reporting.dto.response.ReportResponse;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import com.mdtl.appforge.reporting.entity.ReportEntity;
import com.mdtl.appforge.reporting.exception.BusinessRuleException;
import com.mdtl.appforge.reporting.exception.DuplicateResourceException;
import com.mdtl.appforge.reporting.exception.ResourceNotFoundException;
import com.mdtl.appforge.reporting.mapper.ReportMapper;
import com.mdtl.appforge.reporting.repository.ReportRepository;
import com.mdtl.appforge.reporting.security.CurrentUser;
import com.mdtl.appforge.reporting.service.ReportEngine;
import com.mdtl.appforge.reporting.service.ReportService;
import com.mdtl.appforge.reporting.service.export.CsvExporter;
import com.mdtl.appforge.reporting.service.export.PdfExporter;
import com.mdtl.appforge.reporting.service.export.TableView;
import com.mdtl.appforge.reporting.service.export.XlsxExporter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
@Transactional
public class ReportServiceImpl implements ReportService {

    private final ReportRepository repository;
    private final ReportMapper mapper;
    private final CurrentUser currentUser;
    private final DatasourceServiceClient datasourceClient;
    private final ReportEngine engine;
    private final CsvExporter csv;
    private final XlsxExporter xlsx;
    private final PdfExporter pdf;
    private final int maxRows;

    public ReportServiceImpl(ReportRepository repository, ReportMapper mapper, CurrentUser currentUser,
                             DatasourceServiceClient datasourceClient, ReportEngine engine, CsvExporter csv,
                             XlsxExporter xlsx, PdfExporter pdf,
                             @Value("${appforge.reporting.max-rows:50000}") int maxRows) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
        this.datasourceClient = datasourceClient;
        this.engine = engine;
        this.csv = csv;
        this.xlsx = xlsx;
        this.pdf = pdf;
        this.maxRows = maxRows;
    }

    @Override
    public ReportResponse create(String tenantId, ReportRequest request) {
        String name = request.name().trim();
        if (repository.existsByTenantIdAndApplicationIdAndName(tenantId, request.applicationId(), name)) {
            throw new DuplicateResourceException("A report named '" + name + "' already exists in this application");
        }
        ReportEntity e = mapper.toEntity(request);
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public ReportResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> search(String tenantId, Long applicationId, String search,
                                               Pageable pageable) {
        String term = StringUtils.hasText(search) ? search.trim() : null;
        return PageResponse.of(repository.search(tenantId, applicationId, term, pageable), mapper::toResponse);
    }

    @Override
    public ReportResponse update(String tenantId, Long id, ReportRequest request) {
        ReportEntity e = find(tenantId, id);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndApplicationIdAndNameAndIdNot(tenantId, request.applicationId(), name, id)) {
            throw new DuplicateResourceException("A report named '" + name + "' already exists in this application");
        }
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
    public ReportRunResponse run(String tenantId, Long id, Map<String, Object> params) {
        ReportEntity e = find(tenantId, id);
        Map<String, Object> merged = new HashMap<>(mapper.defaultParams(e));
        if (params != null) {
            merged.putAll(params);
        }
        QueryResult data = datasourceClient.execute(tenantId, e.getQueryId(), merged);
        if (data.rows().size() > maxRows) {
            throw new BusinessRuleException("The query returned " + data.rows().size()
                    + " rows; reports are limited to " + maxRows + ". Add filters or parameters.");
        }
        return engine.run(e.getId(), e.getName(), mapper.definition(e), data);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportFile export(String tenantId, Long id, Map<String, Object> params, ExportFormat format) {
        ReportRunResponse result = run(tenantId, id, params);
        TableView table = TableView.of(result);
        byte[] bytes = switch (format) {
            case CSV -> csv.export(table);
            case XLSX -> xlsx.export(table);
            case PDF -> pdf.export(table);
        };
        return new ExportFile(fileName(result.name()) + "-" + LocalDate.now() + "." + format.extension(),
                format.contentType(), bytes);
    }

    private static String fileName(String name) {
        String s = name == null ? "" : name.replaceAll("[^A-Za-z0-9._-]+", "_").replaceAll("(^_+|_+$)", "");
        return s.isEmpty() ? "report" : s;
    }

    private ReportEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Report", id));
    }
}
