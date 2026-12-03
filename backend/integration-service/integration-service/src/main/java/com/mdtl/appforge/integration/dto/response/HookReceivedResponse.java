package com.mdtl.appforge.integration.dto.response;

import java.time.Instant;

public record HookReceivedResponse(Long eventId, Instant receivedAt) {
}
