package com.mdtl.appforge.designer.validation;

import com.mdtl.appforge.designer.exception.InvalidDesignException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Checks a page component tree: every node is an object {id,type,props,styles,events,children[]};
 * type is required, ids are unique, props/styles/events are objects, children is an array.
 */
@Component
public class LayoutValidator {

    private static final int MAX_DEPTH = 50;

    public void validate(JsonNode layout) {
        Map<String, String> errors = new LinkedHashMap<>();
        check(layout, "layout", new HashSet<>(), errors, 1);
        if (!errors.isEmpty()) {
            throw new InvalidDesignException("Page layout is invalid", errors);
        }
    }

    /** Embeds only allow http(s) URLs; a repeater must name its collection key when set. */
    private static void checkSiteWidget(String type, JsonNode props, String path, Map<String, String> errors) {
        if ("video".equals(type) || "map".equals(type)) {
            String url = FormSchemas.text(props, "url");
            if (url != null && !url.isBlank() && !isHttpUrl(url)) {
                errors.putIfAbsent(path + ".props.url", "must be an http(s) URL");
            }
        } else if ("collectionRepeater".equals(type)) {
            String key = FormSchemas.text(props, "collectionKey");
            if (key != null && !key.isBlank() && !key.matches("^[A-Za-z][A-Za-z0-9_-]{0,99}$")) {
                errors.putIfAbsent(path + ".props.collectionKey", "must be a collection key");
            }
        }
    }

    public static boolean isHttpUrl(String url) {
        return url != null && url.strip().matches("(?i)^https?://[^\\s\"'<>]+$");
    }

    private void check(JsonNode node, String path, Set<String> ids, Map<String, String> errors, int depth) {
        if (depth > MAX_DEPTH) {
            errors.putIfAbsent(path, "nesting deeper than " + MAX_DEPTH + " levels");
            return;
        }
        if (node == null || !node.isObject()) {
            errors.putIfAbsent(path, "must be an object");
            return;
        }
        String type = FormSchemas.text(node, "type");
        if (type == null || type.isBlank()) {
            errors.putIfAbsent(path + ".type", "is required");
        }
        String id = FormSchemas.text(node, "id");
        if (id != null && !ids.add(id)) {
            errors.putIfAbsent(path + ".id", "duplicate id '" + id + "'");
        }
        for (String obj : new String[]{"props", "styles", "events"}) {
            JsonNode x = node.get(obj);
            if (x != null && !x.isNull() && !x.isObject()) {
                errors.putIfAbsent(path + "." + obj, "must be an object");
            }
        }
        checkSiteWidget(type, node.path("props"), path, errors);
        JsonNode children = node.get("children");
        if (children == null || children.isNull()) {
            return;
        }
        if (!children.isArray()) {
            errors.putIfAbsent(path + ".children", "must be an array");
            return;
        }
        for (int i = 0; i < children.size(); i++) {
            check(children.get(i), path + ".children[" + i + "]", ids, errors, depth + 1);
        }
    }
}
