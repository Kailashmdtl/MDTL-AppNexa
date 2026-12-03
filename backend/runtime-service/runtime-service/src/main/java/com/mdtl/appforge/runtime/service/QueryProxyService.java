package com.mdtl.appforge.runtime.service;

import tools.jackson.databind.JsonNode;

import java.util.Map;

public interface QueryProxyService {

    JsonNode run(String tenantId, Long applicationId, Long queryId, Map<String, Object> params);
}
