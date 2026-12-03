package com.mdtl.appforge.datasource.dto.response;

public record ConnectionTestResponse(boolean success, String message, long durationMs) {
}
