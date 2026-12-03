package com.mdtl.appforge.integration.service.impl;

import com.mdtl.appforge.integration.dto.request.PublishEventRequest;
import com.mdtl.appforge.integration.dto.request.WebhookRequest;
import com.mdtl.appforge.integration.dto.response.EventDispatchResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.dto.response.WebhookDeliveryResponse;
import com.mdtl.appforge.integration.dto.response.WebhookResponse;
import com.mdtl.appforge.integration.entity.WebhookEntity;
import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.exception.ResourceNotFoundException;
import com.mdtl.appforge.integration.mapper.IntegrationMapper;
import com.mdtl.appforge.integration.mapper.JsonCodec;
import com.mdtl.appforge.integration.repository.WebhookDeliveryRepository;
import com.mdtl.appforge.integration.repository.WebhookRepository;
import com.mdtl.appforge.integration.security.CryptoService;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.security.Signatures;
import com.mdtl.appforge.integration.service.WebhookService;
import com.mdtl.appforge.integration.validation.HeaderValidator;
import com.mdtl.appforge.integration.validation.UrlGuard;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class WebhookServiceImpl implements WebhookService {

    public static final String ALL_EVENTS = "*";

    private final WebhookRepository repository;
    private final WebhookDeliveryRepository deliveryRepository;
    private final IntegrationMapper mapper;
    private final JsonCodec json;
    private final CryptoService crypto;
    private final UrlGuard urlGuard;
    private final WebhookDispatcher dispatcher;
    private final CurrentUser currentUser;

    public WebhookServiceImpl(WebhookRepository repository, WebhookDeliveryRepository deliveryRepository,
                              IntegrationMapper mapper, JsonCodec json, CryptoService crypto, UrlGuard urlGuard,
                              WebhookDispatcher dispatcher, CurrentUser currentUser) {
        this.repository = repository;
        this.deliveryRepository = deliveryRepository;
        this.mapper = mapper;
        this.json = json;
        this.crypto = crypto;
        this.urlGuard = urlGuard;
        this.dispatcher = dispatcher;
        this.currentUser = currentUser;
    }

    @Override
    public WebhookResponse create(String tenantId, WebhookRequest request) {
        WebhookEntity e = new WebhookEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(request.applicationId());
        e.setCreatedBy(currentUser.id());
        apply(e, request);
        String generated = null;
        String secret = request.secret();
        if (!StringUtils.hasText(secret)) {
            generated = Signatures.randomToken(32);
            secret = generated;
        }
        e.setSecretEnc(crypto.encrypt(secret));
        return mapper.toResponse(repository.save(e), generated);
    }

    @Override
    @Transactional(readOnly = true)
    public WebhookResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WebhookResponse> list(String tenantId, Long applicationId, Pageable pageable) {
        return PageResponse.of(applicationId == null
                ? repository.findByTenantId(tenantId, pageable)
                : repository.findByTenantIdAndApplicationId(tenantId, applicationId, pageable), mapper::toResponse);
    }

    @Override
    public WebhookResponse update(String tenantId, Long id, WebhookRequest request) {
        WebhookEntity e = find(tenantId, id);
        if (!e.getApplicationId().equals(request.applicationId())) {
            throw new BusinessRuleException("A webhook cannot be moved to another application");
        }
        apply(e, request);
        if (StringUtils.hasText(request.secret())) {
            e.setSecretEnc(crypto.encrypt(request.secret()));
        }
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        WebhookEntity e = find(tenantId, id);
        deliveryRepository.deleteByWebhookId(e.getId());
        repository.delete(e);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WebhookDeliveryResponse> deliveries(String tenantId, Long id, Pageable pageable) {
        find(tenantId, id);
        return PageResponse.of(deliveryRepository.findByTenantIdAndWebhookId(tenantId, id, pageable),
                mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public EventDispatchResponse publish(String tenantId, PublishEventRequest request) {
        String event = request.event().trim();
        List<String> deliveryIds = new ArrayList<>();
        for (WebhookEntity w : repository.findByTenantIdAndApplicationIdAndEnabledTrue(tenantId,
                request.applicationId())) {
            List<String> subscribed = IntegrationMapper.splitCsv(w.getEvents());
            if (!subscribed.contains(ALL_EVENTS) && !subscribed.contains(event)) {
                continue;
            }
            String deliveryId = UUID.randomUUID().toString();
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("id", deliveryId);
            envelope.put("event", event);
            envelope.put("tenantId", tenantId);
            envelope.put("applicationId", request.applicationId());
            envelope.put("webhookId", w.getId());
            envelope.put("occurredAt", Instant.now().toString());
            envelope.put("payload", request.payload());
            dispatcher.dispatchAsync(w.getId(), deliveryId, event, json.write(envelope));
            deliveryIds.add(deliveryId);
        }
        return new EventDispatchResponse(request.applicationId(), event, deliveryIds.size(), deliveryIds);
    }

    private void apply(WebhookEntity e, WebhookRequest r) {
        urlGuard.check(r.targetUrl());
        Set<String> events = new LinkedHashSet<>();
        for (String ev : r.events()) {
            String t = ev.trim();
            if (t.contains(",")) {
                throw new BusinessRuleException("Event names cannot contain commas: " + t);
            }
            events.add(t);
        }
        String csv = String.join(",", events);
        if (csv.length() > 2000) {
            throw new BusinessRuleException("Too many events");
        }
        Map<String, String> headers = HeaderValidator.validate(r.headers());
        e.setName(r.name().trim());
        e.setTargetUrl(r.targetUrl().trim());
        e.setEvents(csv);
        e.setHeadersJson(headers.isEmpty() ? null : json.write(headers));
        if (r.enabled() != null) {
            e.setEnabled(r.enabled());
        }
    }

    private WebhookEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Webhook", id));
    }
}
