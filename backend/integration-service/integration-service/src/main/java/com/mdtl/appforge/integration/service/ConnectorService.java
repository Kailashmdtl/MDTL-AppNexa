package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.dto.request.ConnectorCallRequest;
import com.mdtl.appforge.integration.dto.request.ConnectorRequest;
import com.mdtl.appforge.integration.dto.response.ConnectorCallResponse;
import com.mdtl.appforge.integration.dto.response.ConnectorResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface ConnectorService {

    ConnectorResponse create(String tenantId, ConnectorRequest request);

    ConnectorResponse get(String tenantId, Long id);

    PageResponse<ConnectorResponse> list(String tenantId, Pageable pageable);

    ConnectorResponse update(String tenantId, Long id, ConnectorRequest request);

    void delete(String tenantId, Long id);

    ConnectorCallResponse call(String tenantId, Long id, ConnectorCallRequest request);
}
