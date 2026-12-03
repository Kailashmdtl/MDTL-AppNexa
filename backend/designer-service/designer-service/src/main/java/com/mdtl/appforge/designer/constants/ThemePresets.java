package com.mdtl.appforge.designer.constants;

import com.mdtl.appforge.designer.dto.response.ThemePreset;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Built-in site themes served by GET /api/v1/designer/themes. The first one is the default for new sites. */
public final class ThemePresets {

    public static final List<ThemePreset> PRESETS = List.of(
            preset("classic", "Classic", "#1f4e79", "#4f81bd", "#ffffff", "#1a1a1a", "#f39c12",
                    "Georgia, serif", "Arial, sans-serif", "4px", "16px"),
            preset("modern", "Modern", "#111827", "#6366f1", "#f9fafb", "#111827", "#10b981",
                    "Inter, sans-serif", "Inter, sans-serif", "12px", "20px"),
            preset("ocean", "Ocean", "#0e7490", "#06b6d4", "#f0fdfa", "#083344", "#f97316",
                    "Poppins, sans-serif", "Open Sans, sans-serif", "8px", "16px"),
            preset("forest", "Forest", "#166534", "#65a30d", "#f7fee7", "#1a2e05", "#ca8a04",
                    "Merriweather, serif", "Lato, sans-serif", "6px", "16px"),
            preset("sunset", "Sunset", "#c2410c", "#db2777", "#fff7ed", "#431407", "#7c3aed",
                    "Playfair Display, serif", "Source Sans Pro, sans-serif", "16px", "18px"),
            preset("dark", "Dark", "#60a5fa", "#a78bfa", "#0f172a", "#e2e8f0", "#f472b6",
                    "Montserrat, sans-serif", "Roboto, sans-serif", "10px", "18px"),
            preset("minimal", "Minimal", "#000000", "#525252", "#ffffff", "#171717", "#e11d48",
                    "Helvetica, Arial, sans-serif", "Helvetica, Arial, sans-serif", "0px", "24px"));

    private ThemePresets() {
    }

    public static ThemePreset defaultPreset() {
        return PRESETS.get(0);
    }

    private static ThemePreset preset(String key, String name, String primary, String secondary, String background,
                                      String text, String accent, String headingFont, String bodyFont,
                                      String radius, String spacing) {
        Map<String, Object> colors = new LinkedHashMap<>();
        colors.put("primary", primary);
        colors.put("secondary", secondary);
        colors.put("background", background);
        colors.put("text", text);
        colors.put("accent", accent);
        Map<String, Object> theme = new LinkedHashMap<>();
        theme.put("colors", colors);
        theme.put("fonts", Map.of("heading", headingFont, "body", bodyFont));
        theme.put("radius", radius);
        theme.put("spacing", spacing);
        return new ThemePreset(key, name, theme);
    }
}
