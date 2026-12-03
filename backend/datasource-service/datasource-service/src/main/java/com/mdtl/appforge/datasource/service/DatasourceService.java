package com.mdtl.appforge.datasource.service;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.DatasourceRequest;
import com.mdtl.appforge.datasource.dto.response.ConnectionTestResponse;
import com.mdtl.appforge.datasource.dto.response.DatasourceResponse;
import com.mdtl.appforge.datasource.dto.response.PageResponse;
import com.mdtl.appforge.datasource.dto.response.SchemaResponse;
import org.springframework.data.domain.Pageable;

public interface DatasourceService {

    DatasourceResponse create(String tenantId, DatasourceRequest request);

    DatasourceResponse get(String tenantId, Long id);

    PageResponse<DatasourceResponse> search(String tenantId, DatasourceType type, String search, Pageable pageable);

    DatasourceResponse update(String tenantId, Long id, DatasourceRequest request);

    void delete(String tenantId, Long id);

    ConnectionTestResponse testConnection(String tenantId, Long id);

    SchemaResponse schema(String tenantId, Long id);
}
