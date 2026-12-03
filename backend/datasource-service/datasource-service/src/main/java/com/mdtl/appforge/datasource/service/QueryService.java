package com.mdtl.appforge.datasource.service;

import com.mdtl.appforge.datasource.dto.request.ExecuteQueryRequest;
import com.mdtl.appforge.datasource.dto.request.QueryRequest;
import com.mdtl.appforge.datasource.dto.response.PageResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResponse;
import com.mdtl.appforge.datasource.dto.response.QueryResultResponse;
import org.springframework.data.domain.Pageable;

public interface QueryService {

    QueryResponse create(String tenantId, QueryRequest request);

    QueryResponse get(String tenantId, Long id);

    PageResponse<QueryResponse> search(String tenantId, Long applicationId, Long datasourceId, Pageable pageable);

    QueryResponse update(String tenantId, Long id, QueryRequest request);

    void delete(String tenantId, Long id);

    QueryResultResponse execute(String tenantId, Long id, ExecuteQueryRequest request);
}
