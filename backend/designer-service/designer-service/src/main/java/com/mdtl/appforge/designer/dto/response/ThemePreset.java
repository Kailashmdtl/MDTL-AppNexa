package com.mdtl.appforge.designer.dto.response;

import java.util.Map;

/** Built-in theme: theme = {colors{primary,secondary,background,text,accent}, fonts{heading,body}, radius, spacing}. */
public record ThemePreset(String key, String name, Map<String, Object> theme) {
}
