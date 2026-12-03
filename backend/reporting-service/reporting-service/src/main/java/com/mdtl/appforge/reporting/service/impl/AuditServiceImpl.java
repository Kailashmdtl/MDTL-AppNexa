package com.mdtl.appforge.reporting.service.impl;

import com.mdtl.appforge.reporting.dto.request.AuditEventRequest;
import com.mdtl.appforge.reporting.dto.response.AuditLogResponse;
import com.mdtl.appforge.reporting.dto.response.PageResponse;
import com.mdtl.appforge.reporting.entity.AuditLogEntity;
import com.mdtl.appforge.reporting.exception.InvalidRequestException;
import com.mdtl.appforge.reporting.mapper.AuditLogMapper;
import com.mdtl.appforge.reporting.repository.AuditLogRepository;
import com.mdtl.appforge.reporting.security.CurrentUser;
import com.mdtl.appforge.reporting.service.AuditService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
@Transactional
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;
    private final CurrentUser currentUser;

    public AuditServiceImpl(AuditLogRepository repository, AuditLogMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    /** The actor is taken from the event (services act on behalf of a user) or else from the caller's JWT. */
    @Override
    public AuditLogResponse record(String tenantId, AuditEventRequest request) {
        AuditLogEntity e = mapper.toEntity(request);
        e.setTenantId(tenantId);
        e.setActor(StringUtils.hasText(request.actor()) ? request.actor().trim() : currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(String tenantId, String actor, String action, String entityType,
                                                 String entityId, Instant from, Instant to, Pageable pageable) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new InvalidRequestException("'from' must be before 'to'");
        }
        return PageResponse.of(repository.findAll(AuditLogRepository.filter(tenantId, blank(actor), blank(action),
                blank(entityType), blank(entityId), from, to), pageable), mapper::toResponse);
    }

    private static String blank(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
