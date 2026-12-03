package com.mdtl.appforge.integration.dto.response;

public record ConnectorCallResponse(int status, String contentType, String body, long durationMs) {
}
