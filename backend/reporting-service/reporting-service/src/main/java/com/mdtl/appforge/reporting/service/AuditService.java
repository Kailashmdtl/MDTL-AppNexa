package com.mdtl.appforge.reporting.service;

import com.mdtl.appforge.reporting.dto.request.AuditEventRequest;
import com.mdtl.appforge.reporting.dto.response.AuditLogResponse;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface AuditService {

    AuditLogResponse record(String tenantId, AuditEventRequest request);

    PageResponse<AuditLogResponse> search(String tenantId, String actor, String action, String entityType,
                                          String entityId, Instant from, Instant to, Pageable pageable);
}
