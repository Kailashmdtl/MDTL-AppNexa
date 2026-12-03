package com.mdtl.appforge.reporting.dto.response;

import java.util.List;

public record ChartSeries(String name, List<Double> data) {
}
