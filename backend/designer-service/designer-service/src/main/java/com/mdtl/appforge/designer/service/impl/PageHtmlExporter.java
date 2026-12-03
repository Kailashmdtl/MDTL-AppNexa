package com.mdtl.appforge.designer.service.impl;

import com.mdtl.appforge.designer.dto.response.PageExportResponse;
import com.mdtl.appforge.designer.validation.FormSchemas;
import com.mdtl.appforge.designer.validation.LayoutValidator;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Renders a page component tree to static HTML + CSS. All text and attribute values are HTML-escaped;
 * node "styles" become "#id { ... }" rules appended after the page CSS.
 */
@Component
public class PageHtmlExporter {

    private static final Pattern SAFE_ID = Pattern.compile("^[A-Za-z][A-Za-z0-9_-]*$");
    private static final Pattern SAFE_CSS_PROP = Pattern.compile("^-?[a-zA-Z][a-zA-Z0-9-]*$");
    private static final Pattern SAFE_URL = Pattern.compile("^(https?://|data:image/).*",
            Pattern.CASE_INSENSITIVE);

    public PageExportResponse export(JsonNode layout, String pageCss) {
        StringBuilder html = new StringBuilder();
        StringBuilder css = new StringBuilder();
        if (pageCss != null && !pageCss.isBlank()) {
            css.append(pageCss.strip()).append('\n');
        }
        render(layout, html, css, 0);
        return new PageExportResponse(html.toString(), css.toString());
    }

    private void render(JsonNode node, StringBuilder html, StringBuilder css, int depth) {
        if (node == null || !node.isObject() || depth > 50) {
            return;
        }
        String type = String.valueOf(FormSchemas.text(node, "type"));
        JsonNode props = node.path("props");
        String id = FormSchemas.text(node, "id");
        String safeId = id != null && SAFE_ID.matcher(id).matches() ? id : null;
        appendStyles(safeId, node.get("styles"), css);

        StringBuilder attrs = new StringBuilder();
        if (safeId != null) {
            attr(attrs, "id", safeId);
        }
        String cls = "af-" + type.replaceAll("[^A-Za-z0-9_-]", "");
        String extra = FormSchemas.text(props, "className");
        attr(attrs, "class", extra == null ? cls : cls + " " + extra);
        String text = FormSchemas.text(props, "text");

        switch (type) {
            case "heading" -> {
                int level = Math.min(6, Math.max(1, props.path("level").asInt(2)));
                element(html, "h" + level, attrs, escape(text), node, css, depth);
            }
            case "text" -> element(html, "p", attrs, escape(text), node, css, depth);
            case "button" -> {
                attr(attrs, "type", "button");
                if (props.path("disabled").asBoolean(false)) {
                    attrs.append(" disabled");
                }
                element(html, "button", attrs, escape(text == null ? "Button" : text), node, css, depth);
            }
            case "image" -> {
                String src = FormSchemas.text(props, "src");
                attr(attrs, "src", isSafeUrl(src) ? src : "");
                attr(attrs, "alt", FormSchemas.text(props, "alt"));
                html.append("<img").append(attrs).append(">");
            }
            case "input" -> {
                String label = FormSchemas.text(props, "label");
                if (label != null) {
                    html.append("<label>").append(escape(label)).append(' ');
                }
                attr(attrs, "type", FormSchemas.text(props, "inputType") == null ? "text"
                        : FormSchemas.text(props, "inputType").replaceAll("[^a-z-]", ""));
                attr(attrs, "placeholder", FormSchemas.text(props, "placeholder"));
                attr(attrs, "value", FormSchemas.text(props, "value"));
                html.append("<input").append(attrs).append(">");
                if (label != null) {
                    html.append("</label>");
                }
            }
            case "select" -> {
                html.append("<select").append(attrs).append(">");
                for (JsonNode opt : props.path("options")) {
                    String value = opt.isObject() ? FormSchemas.text(opt, "value") : opt.asString();
                    String label = opt.isObject() ? FormSchemas.text(opt, "label") : value;
                    html.append("<option value=\"").append(escape(value)).append("\">")
                            .append(escape(label)).append("</option>");
                }
                html.append("</select>");
            }
            case "table" -> {
                html.append("<table").append(attrs).append("><thead><tr>");
                for (JsonNode col : props.path("columns")) {
                    String title = col.isObject() ? FormSchemas.text(col, "title") : col.asString();
                    html.append("<th>").append(escape(title)).append("</th>");
                }
                html.append("</tr></thead><tbody></tbody></table>");
            }
            case "chart" -> {
                attr(attrs, "data-chart-type", FormSchemas.text(props, "chartType"));
                html.append("<div").append(attrs).append("></div>");
            }
            case "divider" -> html.append("<hr").append(attrs).append(">");
            case "list" -> element(html, "ul", attrs, "", node, css, depth);
            case "form" -> element(html, "form", attrs, "", node, css, depth);
            case "modal" -> {
                attr(attrs, "role", "dialog");
                String title = FormSchemas.text(props, "title");
                element(html, "div", attrs, title == null ? "" : "<h3>" + escape(title) + "</h3>", node, css, depth);
            }
            case "video", "map" -> {
                String url = FormSchemas.text(props, "url");
                if (LayoutValidator.isHttpUrl(url)) {
                    attr(attrs, "src", url.strip());
                    attr(attrs, "sandbox", "allow-scripts allow-same-origin allow-presentation");
                    attr(attrs, "loading", "lazy");
                    attr(attrs, "referrerpolicy", "no-referrer");
                    attr(attrs, "title", "video".equals(type) ? "Video" : "Map");
                    html.append("<iframe").append(attrs).append("></iframe>");
                } else {
                    html.append("<div").append(attrs).append("></div>");
                }
            }
            case "hero" -> {
                String bg = FormSchemas.text(props, "backgroundImage");
                if (bg != null && LayoutValidator.isHttpUrl(bg)) {
                    attr(attrs, "data-background", bg.strip());
                }
                StringBuilder inner = new StringBuilder("<h1>").append(escape(FormSchemas.text(props, "title")))
                        .append("</h1>");
                String subtitle = FormSchemas.text(props, "subtitle");
                if (subtitle != null && !subtitle.isBlank()) {
                    inner.append("<p>").append(escape(subtitle)).append("</p>");
                }
                String cta = FormSchemas.text(props, "ctaText");
                if (cta != null && !cta.isBlank()) {
                    String link = FormSchemas.text(props, "ctaLink");
                    inner.append("<a href=\"").append(escape(isSafeUrl(link) ? link : "#")).append("\">")
                            .append(escape(cta)).append("</a>");
                }
                element(html, "section", attrs, inner.toString(), node, css, depth);
            }
            case "gallery" -> {
                html.append("<div").append(attrs).append('>');
                for (JsonNode img : props.path("images")) {
                    String src = img.isObject() ? FormSchemas.text(img, "src") : img.asString();
                    String alt = img.isObject() ? FormSchemas.text(img, "alt") : "";
                    html.append("<img src=\"").append(escape(isSafeUrl(src) ? src : "")).append("\" alt=\"")
                            .append(escape(alt)).append("\">");
                }
                html.append("</div>");
            }
            case "socialLinks" -> {
                html.append("<ul").append(attrs).append('>');
                for (JsonNode link : props.path("links")) {
                    String url = FormSchemas.text(link, "url");
                    String network = FormSchemas.text(link, "network");
                    html.append("<li><a rel=\"noopener noreferrer\" href=\"")
                            .append(escape(LayoutValidator.isHttpUrl(url) ? url.strip() : "#")).append("\">")
                            .append(escape(network)).append("</a></li>");
                }
                html.append("</ul>");
            }
            case "spacer" -> {
                int height = Math.min(2000, Math.max(0, props.path("height").asInt(32)));
                attr(attrs, "style", "height:" + height + "px");
                html.append("<div").append(attrs).append("></div>");
            }
            case "icon" -> {
                attr(attrs, "data-icon", FormSchemas.text(props, "name"));
                html.append("<span").append(attrs).append("></span>");
            }
            case "navbar" -> {
                attr(attrs, "data-menu", FormSchemas.text(props, "menuId"));
                html.append("<nav").append(attrs).append("></nav>");
            }
            case "loginButton" -> {
                attr(attrs, "type", "button");
                html.append("<button").append(attrs).append('>')
                        .append(escape(FormSchemas.text(props, "loginText"))).append("</button>");
            }
            case "collectionRepeater" -> {
                attr(attrs, "data-collection", FormSchemas.text(props, "collectionKey"));
                element(html, "div", attrs, "", node, css, depth);
            }
            case "memberContainer" -> {
                attr(attrs, "data-member-only", "true");
                element(html, "div", attrs, "", node, css, depth);
            }
            // Rich text is exported escaped (no raw HTML passes through the exporter).
            case "richText" -> element(html, "div", attrs, escape(text), node, css, depth);
            default -> element(html, "div", attrs, escape(text), node, css, depth);
        }
    }

    private void element(StringBuilder html, String tag, StringBuilder attrs, String inner, JsonNode node,
                         StringBuilder css, int depth) {
        html.append('<').append(tag).append(attrs).append('>').append(inner);
        JsonNode children = node.get("children");
        if (children != null && children.isArray()) {
            for (JsonNode child : children) {
                if ("ul".equals(tag)) {
                    html.append("<li>");
                    render(child, html, css, depth + 1);
                    html.append("</li>");
                } else {
                    render(child, html, css, depth + 1);
                }
            }
        }
        html.append("</").append(tag).append('>');
    }

    private void appendStyles(String id, JsonNode styles, StringBuilder css) {
        if (id == null || styles == null || !styles.isObject() || styles.isEmpty()) {
            return;
        }
        StringBuilder rule = new StringBuilder();
        for (Map.Entry<String, JsonNode> e : styles.properties()) {
            String prop = kebab(e.getKey());
            String value = e.getValue().asString().replaceAll("[{}<>;]", "");
            if (SAFE_CSS_PROP.matcher(prop).matches() && !value.isBlank()) {
                rule.append("  ").append(prop).append(": ").append(value.strip()).append(";\n");
            }
        }
        if (!rule.isEmpty()) {
            css.append('#').append(id).append(" {\n").append(rule).append("}\n");
        }
    }

    private static void attr(StringBuilder attrs, String name, String value) {
        if (value != null) {
            attrs.append(' ').append(name).append("=\"").append(escape(value)).append('"');
        }
    }

    /** http(s), data:image, or a relative URL without any scheme (blocks javascript: and friends). */
    static boolean isSafeUrl(String src) {
        if (src == null || src.isBlank()) {
            return false;
        }
        String s = src.strip();
        if (SAFE_URL.matcher(s).matches()) {
            return true;
        }
        int colon = s.indexOf(':');
        int slash = s.indexOf('/');
        return colon < 0 || (slash >= 0 && slash < colon);
    }

    static String kebab(String camel) {
        return camel.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase();
    }

    public static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(ch);
            }
        }
        return out.toString();
    }
}
