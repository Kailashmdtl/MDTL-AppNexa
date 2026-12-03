package com.mdtl.appforge.integration.dto.response;

import java.util.List;

/** Deliveries run asynchronously; poll GET /api/v1/webhooks/{id}/deliveries for results. */
public record EventDispatchResponse(Long applicationId, String event, int webhooksMatched, List<String> deliveryIds) {
}
