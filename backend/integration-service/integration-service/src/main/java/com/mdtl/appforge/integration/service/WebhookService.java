package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.dto.request.PublishEventRequest;
import com.mdtl.appforge.integration.dto.request.WebhookRequest;
import com.mdtl.appforge.integration.dto.response.EventDispatchResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.dto.response.WebhookDeliveryResponse;
import com.mdtl.appforge.integration.dto.response.WebhookResponse;
import org.springframework.data.domain.Pageable;

public interface WebhookService {

    WebhookResponse create(String tenantId, WebhookRequest request);

    WebhookResponse get(String tenantId, Long id);

    PageResponse<WebhookResponse> list(String tenantId, Long applicationId, Pageable pageable);

    WebhookResponse update(String tenantId, Long id, WebhookRequest request);

    void delete(String tenantId, Long id);

    PageResponse<WebhookDeliveryResponse> deliveries(String tenantId, Long id, Pageable pageable);

    EventDispatchResponse publish(String tenantId, PublishEventRequest request);
}
