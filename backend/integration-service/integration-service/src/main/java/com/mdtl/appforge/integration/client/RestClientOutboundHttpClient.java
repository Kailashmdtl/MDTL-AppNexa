package com.mdtl.appforge.integration.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/** RestClient on the JDK HttpClient with timeouts, no redirects and a 1 MB response cap. */
@Component
public class RestClientOutboundHttpClient implements OutboundHttpClient {

    static final int MAX_RESPONSE_BYTES = 1024 * 1024;

    private final RestClient restClient;

    public RestClientOutboundHttpClient(RestClient.Builder builder,
                                        @Value("${appforge.integration.http.connect-timeout-ms:5000}") long connectMs,
                                        @Value("${appforge.integration.http.read-timeout-ms:15000}") long readMs) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectMs))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofMillis(readMs));
        this.restClient = builder.clone().requestFactory(factory).build();
    }

    @Override
    public HttpResult exchange(String method, URI uri, Map<String, String> headers, String body) {
        RestClient.RequestBodySpec spec = restClient.method(HttpMethod.valueOf(method)).uri(uri)
                .headers(h -> headers.forEach(h::set));
        if (body != null) {
            spec.body(body);
        }
        return spec.exchange((req, res) -> {
            String text;
            try (InputStream in = res.getBody()) {
                text = new String(in.readNBytes(MAX_RESPONSE_BYTES), StandardCharsets.UTF_8);
            }
            return new HttpResult(res.getStatusCode().value(), text,
                    res.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE));
        });
    }
}
