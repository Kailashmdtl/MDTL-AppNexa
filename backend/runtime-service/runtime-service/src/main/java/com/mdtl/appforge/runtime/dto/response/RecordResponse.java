package com.mdtl.appforge.runtime.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** actionsToRun = actions returned by workflow-service for the client to execute (empty when rules are off). */
public record RecordResponse(Long id, Long applicationId, String collectionKey, Map<String, Object> data,
                             long version, String createdBy, Instant createdAt, String updatedBy,
                             Instant updatedAt, List<Object> actionsToRun) {
}
