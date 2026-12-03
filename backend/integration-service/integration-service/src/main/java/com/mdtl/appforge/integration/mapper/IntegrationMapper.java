package com.mdtl.appforge.integration.mapper;

import com.mdtl.appforge.integration.dto.response.*;
import com.mdtl.appforge.integration.entity.*;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/** Entity to DTO mapping for every resource of this service. Secrets are never mapped out. */
@Component
public class IntegrationMapper {

    private final JsonCodec json;

    public IntegrationMapper(JsonCodec json) {
        this.json = json;
    }

    public static List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public WebhookResponse toResponse(WebhookEntity e, String generatedSecret) {
        return new WebhookResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getTargetUrl(),
                splitCsv(e.getEvents()), json.readStringMap(e.getHeadersJson()), e.getSecretEnc() != null,
                generatedSecret, e.isEnabled(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedAt());
    }

    public WebhookResponse toResponse(WebhookEntity e) {
        return toResponse(e, null);
    }

    public WebhookDeliveryResponse toResponse(WebhookDeliveryEntity e) {
        return new WebhookDeliveryResponse(e.getId(), e.getWebhookId(), e.getDeliveryId(), e.getEvent(),
                e.getAttempt(), e.getStatusCode(), e.isSuccess(), e.getDurationMs(), e.getError(), e.getCreatedAt());
    }

    public IncomingHookResponse toResponse(IncomingHookEntity e, String token, String url) {
        return new IncomingHookResponse(e.getId(), e.getApplicationId(), e.getName(), e.isEnabled(), token, url,
                e.getCreatedBy(), e.getCreatedAt());
    }

    public IncomingHookResponse toResponse(IncomingHookEntity e) {
        return toResponse(e, null, null);
    }

    public IncomingEventResponse toResponse(IncomingEventEntity e) {
        return new IncomingEventResponse(e.getId(), e.getHookId(), e.getApplicationId(), e.getContentType(),
                e.getPayload(), e.getSourceIp(), e.getReceivedAt());
    }

    public EmailTemplateResponse toResponse(EmailTemplateEntity e) {
        return new EmailTemplateResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(),
                e.getSubject(), e.getBody(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }

    public EmailLogResponse toResponse(EmailLogEntity e) {
        return new EmailLogResponse(e.getId(), e.getTemplateId(), splitCsv(e.getRecipients()), e.getSubject(),
                e.getStatus(), e.getError(), e.getCreatedBy(), e.getCreatedAt(), e.getSentAt());
    }

    public ConnectorResponse toResponse(ConnectorEntity e) {
        return new ConnectorResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getBaseUrl(),
                e.getAuthType(), e.getAuthHeader(), e.getUsername(), e.getSecretEnc() != null, e.getCreatedBy(),
                e.getCreatedAt(), e.getUpdatedAt());
    }
}
