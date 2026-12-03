package com.mdtl.appforge.datasource.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.Map;

/** Parameter values by name; limit = max rows (default 1000, max 10000). */
public record ExecuteQueryRequest(Map<String, Object> params, @Min(1) @Max(10000) Integer limit) {
}
