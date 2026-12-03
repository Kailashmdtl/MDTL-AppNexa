package com.mdtl.appforge.reporting.dto.request;

import java.util.Map;

/** Parameters applied to every widget (widget params override them). */
public record DashboardDataRequest(Map<String, Object> params) {
}
