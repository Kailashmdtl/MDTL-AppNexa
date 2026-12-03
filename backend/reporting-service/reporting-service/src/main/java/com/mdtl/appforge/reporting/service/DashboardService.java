package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.dto.request.DashboardRequest;
import com.mdtl.appforge.reporting.dto.response.DashboardDataResponse;
import com.mdtl.appforge.reporting.dto.response.DashboardResponse;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface DashboardService {

    DashboardResponse create(String tenantId, DashboardRequest request);

    DashboardResponse get(String tenantId, Long id);

    PageResponse<DashboardResponse> search(String tenantId, Long applicationId, String search, Pageable pageable);

    DashboardResponse update(String tenantId, Long id, DashboardRequest request);

    void delete(String tenantId, Long id);

    DashboardDataResponse data(String tenantId, Long id, Map<String, Object> params);
}
