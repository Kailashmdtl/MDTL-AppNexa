package com.mdtl.appforge.integration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * Create / update an outgoing webhook. events: event names or "*". secret: HMAC signing secret
 * (generated on create when empty; on update null keeps the current one).
 */
public record WebhookRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 2000) String targetUrl,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 150) String> events,
        @Size(max = 20) Map<String, String> headers,
        @Size(min = 16, max = 200) String secret,
        Boolean enabled) {
}
