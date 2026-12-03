package com.mdtl.appforge.integration.service.impl;

import com.mdtl.appforge.integration.constants.ApiPaths;
import com.mdtl.appforge.integration.dto.request.IncomingHookRequest;
import com.mdtl.appforge.integration.dto.response.HookReceivedResponse;
import com.mdtl.appforge.integration.dto.response.IncomingEventResponse;
import com.mdtl.appforge.integration.dto.response.IncomingHookResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.entity.IncomingEventEntity;
import com.mdtl.appforge.integration.entity.IncomingHookEntity;
import com.mdtl.appforge.integration.exception.PayloadTooLargeException;
import com.mdtl.appforge.integration.exception.ResourceNotFoundException;
import com.mdtl.appforge.integration.mapper.IntegrationMapper;
import com.mdtl.appforge.integration.repository.IncomingEventRepository;
import com.mdtl.appforge.integration.repository.IncomingHookRepository;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.security.Signatures;
import com.mdtl.appforge.integration.service.IncomingHookService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
@Transactional
public class IncomingHookServiceImpl implements IncomingHookService {

    private static final int TOKEN_BYTES = 32;

    private final IncomingHookRepository hooks;
    private final IncomingEventRepository events;
    private final IntegrationMapper mapper;
    private final CurrentUser currentUser;
    private final String publicBaseUrl;
    private final int maxPayloadBytes;

    public IncomingHookServiceImpl(IncomingHookRepository hooks, IncomingEventRepository events,
                                   IntegrationMapper mapper, CurrentUser currentUser,
                                   @Value("${appforge.integration.public-base-url:http://localhost:8089}") String publicBaseUrl,
                                   @Value("${appforge.integration.incoming.max-payload-bytes:262144}") int maxPayloadBytes) {
        this.hooks = hooks;
        this.events = events;
        this.mapper = mapper;
        this.currentUser = currentUser;
        this.publicBaseUrl = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        this.maxPayloadBytes = maxPayloadBytes;
    }

    @Override
    public IncomingHookResponse create(String tenantId, IncomingHookRequest request) {
        String token = Signatures.randomToken(TOKEN_BYTES);
        IncomingHookEntity e = new IncomingHookEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(request.applicationId());
        e.setName(request.name().trim());
        e.setTokenHash(Signatures.sha256Hex(token));
        e.setCreatedBy(currentUser.id());
        return mapper.toResponse(hooks.save(e), token, publicBaseUrl + ApiPaths.HOOKS + "/" + token);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<IncomingHookResponse> list(String tenantId, Long applicationId, Pageable pageable) {
        return PageResponse.of(applicationId == null
                ? hooks.findByTenantId(tenantId, pageable)
                : hooks.findByTenantIdAndApplicationId(tenantId, applicationId, pageable), mapper::toResponse);
    }

    @Override
    public IncomingHookResponse setEnabled(String tenantId, Long id, boolean enabled) {
        IncomingHookEntity e = find(tenantId, id);
        e.setEnabled(enabled);
        return mapper.toResponse(hooks.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        IncomingHookEntity e = find(tenantId, id);
        events.deleteByHookId(e.getId());
        hooks.delete(e);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<IncomingEventResponse> events(String tenantId, Long id, Pageable pageable) {
        find(tenantId, id);
        return PageResponse.of(events.findByTenantIdAndHookId(tenantId, id, pageable), mapper::toResponse);
    }

    @Override
    public HookReceivedResponse receive(String token, String contentType, String payload, String sourceIp) {
        IncomingHookEntity hook = (token == null || token.length() > 100) ? null
                : hooks.findByTokenHash(Signatures.sha256Hex(token)).filter(IncomingHookEntity::isEnabled).orElse(null);
        if (hook == null) {
            // Same answer for unknown and disabled tokens.
            throw new ResourceNotFoundException("Hook", "unknown token");
        }
        if (payload != null && payload.getBytes(StandardCharsets.UTF_8).length > maxPayloadBytes) {
            throw new PayloadTooLargeException("Payload exceeds " + maxPayloadBytes + " bytes");
        }
        IncomingEventEntity ev = new IncomingEventEntity();
        ev.setTenantId(hook.getTenantId());
        ev.setHookId(hook.getId());
        ev.setApplicationId(hook.getApplicationId());
        ev.setContentType(contentType == null || contentType.length() <= 200 ? contentType : contentType.substring(0, 200));
        ev.setPayload(payload);
        ev.setSourceIp(sourceIp);
        IncomingEventEntity saved = events.save(ev);
        return new HookReceivedResponse(saved.getId(), saved.getReceivedAt());
    }

    private IncomingHookEntity find(String tenantId, Long id) {
        return hooks.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Incoming hook", id));
    }
}
