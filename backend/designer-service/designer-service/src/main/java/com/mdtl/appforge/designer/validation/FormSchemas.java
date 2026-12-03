package com.mdtl.appforge.designer.validation;

import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/** Helpers to walk a Form.io-like schema. */
public final class FormSchemas {

    private FormSchemas() {
    }

    /** Direct child components: "components" (panel, tabs, datagrid) and "columns[*].components" (columns). */
    public static List<JsonNode> children(JsonNode component) {
        List<JsonNode> out = new ArrayList<>();
        JsonNode comps = component.get("components");
        if (comps != null && comps.isArray()) {
            comps.forEach(out::add);
        }
        JsonNode cols = component.get("columns");
        if (cols != null && cols.isArray()) {
            for (JsonNode col : cols) {
                JsonNode cc = col.get("components");
                if (cc != null && cc.isArray()) {
                    cc.forEach(out::add);
                }
            }
        }
        return out;
    }

    public static String text(JsonNode node, String field) {
        JsonNode v = node == null ? null : node.get(field);
        return v == null || v.isNull() ? null : v.asString();
    }
}
