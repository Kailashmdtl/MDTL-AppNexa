package com.mdtl.appforge.integration.service;

import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.security.CryptoService;
import com.mdtl.appforge.integration.security.Signatures;
import com.mdtl.appforge.integration.validation.UrlGuard;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** HMAC signature, AES-GCM encryption and the SSRF guard. */
class SecurityPrimitivesTest {

    @Test
    void signatureMatchesKnownHmacSha256Vector() {
        // RFC 4231-style check computed independently: HMAC-SHA256("key", "The quick brown fox jumps over the lazy dog")
        assertThat(Signatures.sign("key", "The quick brown fox jumps over the lazy dog"))
                .isEqualTo("sha256=f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8");
        String sig = Signatures.sign("secret", "{\"a\":1}");
        assertThat(Signatures.verify("secret", "{\"a\":1}", sig)).isTrue();
        assertThat(Signatures.verify("other", "{\"a\":1}", sig)).isFalse();
        assertThat(Signatures.verify("secret", "{\"a\":2}", sig)).isFalse();
    }

    @Test
    void tokensAreUrlSafeAndLongEnough() {
        String t = Signatures.randomToken(32);
        assertThat(t).hasSize(43).matches("[A-Za-z0-9_-]+");
        assertThat(Signatures.randomToken(32)).isNotEqualTo(t);
    }

    @Test
    void cryptoRoundTripsAndRejectsWrongKey() {
        CryptoService crypto = new CryptoService(CryptoService.randomKey());
        String enc = crypto.encrypt("s3cr3t-value");
        assertThat(enc).startsWith("v1:").doesNotContain("s3cr3t");
        assertThat(crypto.encrypt("s3cr3t-value")).isNotEqualTo(enc);
        assertThat(crypto.decrypt(enc)).isEqualTo("s3cr3t-value");
        CryptoService other = new CryptoService(CryptoService.randomKey());
        assertThatThrownBy(() -> other.decrypt(enc)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void urlGuardBlocksSchemesLocalAndPrivateTargets() throws Exception {
        UrlGuard guard = new UrlGuard(false, host -> new InetAddress[]{InetAddress.getByName(host)});
        for (String url : new String[]{"ftp://example.com/x", "file:///etc/passwd", "http://localhost:8080/",
                "http://127.0.0.1/", "http://10.1.2.3/", "http://172.16.0.1/", "http://192.168.1.1/",
                "http://169.254.169.254/latest/meta-data", "http://[::1]/", "http://0.0.0.0/",
                "http://100.64.0.1/", "http://[fd00::1]/", "http://[::ffff:127.0.0.1]/", "https://user:pw@8.8.8.8/"}) {
            assertThatThrownBy(() -> guard.check(url)).as(url).isInstanceOf(BusinessRuleException.class);
        }
        assertThat(guard.check("https://8.8.8.8/hook").getHost()).isEqualTo("8.8.8.8");
    }

    @Test
    void urlGuardChecksEveryResolvedAddress() throws Exception {
        InetAddress pub = InetAddress.getByName("8.8.8.8");
        InetAddress priv = InetAddress.getByName("10.0.0.5");
        UrlGuard guard = new UrlGuard(false, host -> new InetAddress[]{pub, priv});
        assertThatThrownBy(() -> guard.check("https://rebind.example.com/")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void privateTargetsAllowedWhenConfigured() {
        UrlGuard guard = new UrlGuard(true, host -> {
            throw new AssertionError("no DNS needed");
        });
        assertThat(guard.check("http://localhost:9000/x").getPort()).isEqualTo(9000);
        assertThatThrownBy(() -> guard.check("gopher://localhost/")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void templateRendererEscapesHtmlAndStripsSubjectNewlines() {
        TemplateRenderer r = new TemplateRenderer();
        assertThat(r.renderHtml("<p>Hi {{ name }}, {{missing}}order {{id}}</p>",
                java.util.Map.of("name", "<b>Bob</b> & co", "id", 42)))
                .isEqualTo("<p>Hi &lt;b&gt;Bob&lt;/b&gt; &amp; co, order 42</p>");
        assertThat(r.renderHtml("{{a}}", java.util.Map.of("a", "{{b}} $1", "b", "x"))).isEqualTo("{{b}} $1");
        assertThat(r.renderSubject("Hello {{n}}", java.util.Map.of("n", "A\r\nBcc: x@y.z")))
                .isEqualTo("Hello A Bcc: x@y.z");
    }
}
