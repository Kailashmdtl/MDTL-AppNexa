package com.mdtl.appforge.integration.service;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces {{name}} (optional spaces, names [A-Za-z0-9_.-]) with variable values.
 * Unknown variables render as empty text. Values are inserted, never re-evaluated as placeholders.
 */
@Component
public class TemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_.-]+)\\s*}}");

    /** For HTML bodies: every value is HTML-escaped. */
    public String renderHtml(String template, Map<String, ?> variables) {
        return render(template, variables, true);
    }

    /** For the subject line: plain text, CR/LF removed (no header injection). */
    public String renderSubject(String template, Map<String, ?> variables) {
        return render(template, variables, false).replaceAll("[\\r\\n]+", " ").trim();
    }

    private String render(String template, Map<String, ?> variables, boolean escapeHtml) {
        if (template == null) {
            return "";
        }
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = variables == null ? null : variables.get(m.group(1));
            String text = value == null ? "" : String.valueOf(value);
            if (escapeHtml) {
                text = HtmlUtils.htmlEscape(text);
            }
            m.appendReplacement(out, Matcher.quoteReplacement(text));
        }
        m.appendTail(out);
        return out.toString();
    }
}
