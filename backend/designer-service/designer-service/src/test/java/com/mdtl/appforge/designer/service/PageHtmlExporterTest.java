package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.dto.response.PageExportResponse;
import com.mdtl.appforge.designer.service.impl.PageHtmlExporter;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class PageHtmlExporterTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final PageHtmlExporter exporter = new PageHtmlExporter();

    @Test
    void rendersTreeRecursivelyWithStyles() {
        PageExportResponse r = exporter.export(json.readTree("""
                {"id":"root","type":"container","styles":{"paddingTop":"8px"},"children":[
                  {"id":"h","type":"heading","props":{"text":"Hello","level":1}},
                  {"id":"b","type":"button","props":{"text":"Go"}},
                  {"id":"d","type":"divider"}
                ]}"""), "body { margin: 0; }");
        assertThat(r.html()).isEqualTo("<div id=\"root\" class=\"af-container\">"
                + "<h1 id=\"h\" class=\"af-heading\">Hello</h1>"
                + "<button id=\"b\" class=\"af-button\" type=\"button\">Go</button>"
                + "<hr id=\"d\" class=\"af-divider\"></div>");
        assertThat(r.css()).startsWith("body { margin: 0; }").contains("#root {\n  padding-top: 8px;\n}");
    }

    @Test
    void escapesTextAndAttributes() {
        PageExportResponse r = exporter.export(json.readTree("""
                {"id":"t","type":"text","props":{"text":"<script>alert('x')</script>","className":"a\\" onclick=\\"x"}}"""),
                null);
        assertThat(r.html()).doesNotContain("<script>").contains("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;")
                .contains("class=\"af-text a&quot; onclick=&quot;x\"");
    }

    @Test
    void blocksScriptUrlsAndCssInjection() {
        PageExportResponse r = exporter.export(json.readTree("""
                {"id":"i","type":"image","props":{"src":"javascript:alert(1)","alt":"a"},
                 "styles":{"color":"red;} body{display:none"}}"""), null);
        assertThat(r.html()).contains("src=\"\"");
        assertThat(r.css()).doesNotContain("}  body").contains("color: red body");
    }

    @Test
    void rendersSelectTableAndList() {
        PageExportResponse r = exporter.export(json.readTree("""
                {"type":"container","children":[
                  {"type":"select","props":{"options":[{"label":"One","value":"1"}]}},
                  {"type":"table","props":{"columns":[{"key":"id","title":"ID"}]}},
                  {"type":"list","children":[{"type":"text","props":{"text":"x"}}]}
                ]}"""), null);
        assertThat(r.html()).contains("<option value=\"1\">One</option>")
                .contains("<th>ID</th>")
                .contains("<ul class=\"af-list\"><li><p class=\"af-text\">x</p></li></ul>");
        assertThat(r.css()).isEmpty();
    }
}
