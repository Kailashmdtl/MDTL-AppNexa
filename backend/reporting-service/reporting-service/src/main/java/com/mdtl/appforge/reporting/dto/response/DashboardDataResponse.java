package com.mdtl.appforge.reporting.dto.response;

import java.time.Instant;
import java.util.List;

public record DashboardDataResponse(Long dashboardId, String name, Instant generatedAt, List<WidgetData> widgets) {
}
