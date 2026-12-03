package com.mdtl.appforge.workflow.dto.response;

public record ExpressionCheckResponse(boolean valid, Object result, String error) {
}
