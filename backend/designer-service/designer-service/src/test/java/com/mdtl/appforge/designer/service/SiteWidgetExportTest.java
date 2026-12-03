package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.service.impl.PageHtmlExporter;
import com.mdtl.appforge.designer.validation.LayoutValidator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SiteWidgetExportTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void validatorRejectsNonHttpEmbedUrls() {
        LayoutValidator v = new LayoutValidator();
        assertThatThrownBy(() -> v.validate(json.readTree(
                "{\"id\":\"r\",\"type\":\"container\",\"children\":[{\"id\":\"v\",\"type\":\"video\",\"props\":{\"url\":\"javascript:alert(1)\"}}]}")))
                .isInstanceOf(InvalidDesignException.class)
                .satisfies(ex -> assertThat(((InvalidDesignException) ex).getFieldErrors())
                        .containsKey("layout.children[0].props.url"));
        v.validate(json.readTree("{\"id\":\"m\",\"type\":\"map\",\"props\":{\"url\":\"https://maps.example.com/e?q=1\"}}"));
    }

    @Test
    void exporterEmbedsOnlyHttpUrlsInSandboxedIframesAndEscapesText() {
        String html = new PageHtmlExporter().export(json.readTree("""
                {"id":"r","type":"container","children":[
                  {"id":"v","type":"video","props":{"url":"https://video.example.com/embed/1?a=1&b=2"}},
                  {"id":"m","type":"map","props":{"url":"javascript:alert(1)"}},
                  {"id":"h","type":"hero","props":{"title":"<b>Hi</b>","ctaText":"Go","ctaLink":"javascript:x()"}},
                  {"id":"rt","type":"richText","props":{"text":"<script>x</script>"}},
                  {"id":"s","type":"socialLinks","props":{"links":[{"network":"fb","url":"javascript:1"}]}},
                  {"id":"g","type":"gallery","props":{"images":[{"src":"https://i/1.png","alt":"<a>"}]}}
                ]}"""), null).html();

        assertThat(html).contains("<iframe id=\"v\"")
                .contains("src=\"https://video.example.com/embed/1?a=1&amp;b=2\"")
                .contains("sandbox=\"allow-scripts allow-same-origin allow-presentation\"")
                .doesNotContain("javascript:")
                .doesNotContain("<script>")
                .contains("&lt;b&gt;Hi&lt;/b&gt;")
                .contains("alt=\"&lt;a&gt;\"");
        assertThat(html.indexOf("<iframe")).isEqualTo(html.lastIndexOf("<iframe"));
    }
}
