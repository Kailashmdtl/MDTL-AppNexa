package com.mdtl.appforge.designer.dto.response;

import java.util.List;
import java.util.Map;

/** One entry of the designer palette. */
public record ComponentDefinition(
        String type,
        String label,
        String category,
        String icon,
        boolean container,
        Map<String, Object> defaultProps,
        Map<String, Object> defaultStyles,
        List<String> events) {
}
