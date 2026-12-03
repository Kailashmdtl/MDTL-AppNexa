package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.constants.ExportFormat;
import com.mdtl.appforge.reporting.dto.request.ReportRequest;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import com.mdtl.appforge.reporting.dto.response.ReportResponse;
import com.mdtl.appforge.reporting.dto.response.ReportRunResponse;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface ReportService {

    ReportResponse create(String tenantId, ReportRequest request);

    ReportResponse get(String tenantId, Long id);

    PageResponse<ReportResponse> search(String tenantId, Long applicationId, String search, Pageable pageable);

    ReportResponse update(String tenantId, Long id, ReportRequest request);

    void delete(String tenantId, Long id);

    ReportRunResponse run(String tenantId, Long id, Map<String, Object> params);

    ExportFile export(String tenantId, Long id, Map<String, Object> params, ExportFormat format);

    record ExportFile(String filename, String contentType, byte[] content) {
    }
}
