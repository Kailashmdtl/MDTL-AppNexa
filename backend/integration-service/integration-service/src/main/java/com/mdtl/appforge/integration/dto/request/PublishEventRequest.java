package com.mdtl.appforge.integration.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** An application event to fan out to subscribed webhooks. payload = any JSON value. */
public record PublishEventRequest(
        @NotNull Long applicationId,
        @NotBlank @Size(max = 150) String event,
        Object payload) {
}
