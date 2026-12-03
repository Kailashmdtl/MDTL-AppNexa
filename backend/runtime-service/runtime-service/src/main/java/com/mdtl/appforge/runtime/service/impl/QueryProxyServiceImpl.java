package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.client.DatasourceClient;
import com.mdtl.appforge.runtime.service.QueryProxyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.Map;

/** Forwards query execution to datasource-service (the runtime viewer never talks to it directly). */
@Service
public class QueryProxyServiceImpl implements QueryProxyService {

    private static final Logger log = LoggerFactory.getLogger(QueryProxyServiceImpl.class);

    private final DatasourceClient datasourceClient;

    public QueryProxyServiceImpl(DatasourceClient datasourceClient) {
        this.datasourceClient = datasourceClient;
    }

    @Override
    public JsonNode run(String tenantId, Long applicationId, Long queryId, Map<String, Object> params) {
        log.debug("Running query {} for application {} (tenant {})", queryId, applicationId, tenantId);
        return datasourceClient.execute(tenantId, queryId, params == null ? Map.of() : params);
    }
}
