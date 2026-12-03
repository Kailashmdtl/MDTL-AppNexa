package com.mdtl.appforge.template.service.impl;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** {{name}} placeholder handling for JSON template content. Values are JSON-string escaped. */
public final class Placeholders {

    public static final Pattern TOKEN = Pattern.compile("\\{\\{\\s*([A-Za-z][A-Za-z0-9_.-]*)\\s*}}");

    private Placeholders() {
    }

    /** Distinct placeholder names in order of first appearance. */
    public static List<String> find(String content) {
        Set<String> names = new LinkedHashSet<>();
        Matcher m = TOKEN.matcher(content == null ? "" : content);
        while (m.find()) {
            names.add(m.group(1));
        }
        return new ArrayList<>(names);
    }

    /** Replaces known placeholders; unknown ones are left untouched. */
    public static String replace(String content, Map<String, String> values) {
        Map<String, String> v = values == null ? Map.of() : values;
        Matcher m = TOKEN.matcher(content);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String value = v.get(m.group(1));
            String replacement = value == null ? m.group() : escapeJson(value);
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    static String escapeJson(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
