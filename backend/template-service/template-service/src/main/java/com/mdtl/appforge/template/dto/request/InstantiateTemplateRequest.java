package com.mdtl.appforge.template.dto.request;

import java.util.Map;

/** Values for the {{placeholder}} tokens of a template, e.g. {"title": "Employees"}. */
public record InstantiateTemplateRequest(Map<String, String> values) {
}
