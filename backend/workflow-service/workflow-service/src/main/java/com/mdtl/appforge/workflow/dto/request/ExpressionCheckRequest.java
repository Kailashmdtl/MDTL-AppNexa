package com.mdtl.appforge.workflow.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record ExpressionCheckRequest(@NotBlank String expression, Map<String, Object> data) {
}
