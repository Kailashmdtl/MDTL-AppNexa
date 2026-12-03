package com.mdtl.appforge.reporting.dto.request;

import java.util.Map;

/** Runtime parameters; they override the report's default params. */
public record RunReportRequest(Map<String, Object> params) {
}
