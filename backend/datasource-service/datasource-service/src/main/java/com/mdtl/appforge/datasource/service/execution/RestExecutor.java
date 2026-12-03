package com.mdtl.appforge.datasource.service.execution;

import com.mdtl.appforge.datasource.dto.request.QueryParameter;
import com.mdtl.appforge.datasource.dto.request.RestConfig;
import com.mdtl.appforge.datasource.dto.response.QueryResultResponse;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.exception.QueryExecutionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Executes REST queries with RestClient. {{name}} values are URL-encoded in the path, JSON-escaped in the body. */
@Component
public class RestExecutor {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([A-Za-z_][A-Za-z0-9_.]*)\\s*}}");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient.Builder builder;
    private final int connectTimeoutSeconds;

    public RestExecutor(RestClient.Builder builder,
                        @Value("${appforge.datasource.connect-timeout-seconds:5}") int connectTimeoutSeconds) {
        this.builder = builder;
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }

    public QueryResultResponse execute(DatasourceEntity ds, Map<String, String> dsHeaders, String secret,
                                       RestConfig rest, List<QueryParameter> definitions, Map<String, Object> values,
                                       int rowLimit, int timeoutSeconds) {
        ParameterResolver resolver = new ParameterResolver(definitions, values);
        String path = substitute(rest.path() == null ? "" : rest.path(),
                v -> URLEncoder.encode(String.valueOf(v), StandardCharsets.UTF_8).replace("+", "%20"), resolver);
        URI uri = buildUri(ds.getBaseUrl(), path);
        HttpMethod method = HttpMethod.valueOf(rest.method() == null ? "GET" : rest.method());

        Map<String, String> headers = new LinkedHashMap<>();
        if (dsHeaders != null) {
            headers.putAll(dsHeaders);
        }
        if (rest.headers() != null) {
            rest.headers().forEach((k, v) -> headers.put(k, substitute(v, String::valueOf, resolver)));
        }
        if (StringUtils.hasText(secret)) {
            headers.put(StringUtils.hasText(ds.getSecretHeader()) ? ds.getSecretHeader() : "Authorization", secret);
        }
        headers.forEach((k, v) -> {
            if (v != null && (v.contains("\r") || v.contains("\n"))) {
                throw new BusinessRuleException("Header '" + k + "' contains a line break");
            }
        });

        long start = System.nanoTime();
        try {
            RestClient.RequestBodySpec spec = client(timeoutSeconds).method(method).uri(uri)
                    .headers(h -> headers.forEach(h::set));
            if (StringUtils.hasText(rest.body()) && method != HttpMethod.GET) {
                String body = substitute(rest.body(), RestExecutor::jsonFragment, resolver);
                spec = spec.contentType(MediaType.APPLICATION_JSON);
                spec.body(body);
            }
            ResponseEntity<String> response = spec.retrieve().toEntity(String.class);
            return toResult(response.getBody(), rowLimit, (System.nanoTime() - start) / 1_000_000);
        } catch (RestClientResponseException e) {
            throw new QueryExecutionException("REST call returned HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new QueryExecutionException("REST call failed: " + e.getMessage(), e);
        }
    }

    /** GET on the base URL; any status below 500 counts as reachable. */
    public String test(DatasourceEntity ds, Map<String, String> dsHeaders, String secret) {
        Map<String, String> headers = new LinkedHashMap<>(dsHeaders == null ? Map.of() : dsHeaders);
        if (StringUtils.hasText(secret)) {
            headers.put(StringUtils.hasText(ds.getSecretHeader()) ? ds.getSecretHeader() : "Authorization", secret);
        }
        try {
            ResponseEntity<Void> r = client(connectTimeoutSeconds).get().uri(buildUri(ds.getBaseUrl(), ""))
                    .headers(h -> headers.forEach(h::set)).retrieve().toBodilessEntity();
            return "HTTP " + r.getStatusCode().value();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().is5xxServerError()) {
                throw new QueryExecutionException("HTTP " + e.getStatusCode().value(), e);
            }
            return "HTTP " + e.getStatusCode().value();
        } catch (RestClientException e) {
            throw new QueryExecutionException(e.getMessage(), e);
        }
    }

    static String substitute(String template, Function<Object, String> encoder, ParameterResolver resolver) {
        if (template == null) {
            return null;
        }
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object v = resolver.resolve(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(v == null ? "" : encoder.apply(v)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Value for inside a JSON body: strings are escaped (write "{{x}}" in the template), others as JSON literals. */
    private static String jsonFragment(Object v) {
        String json = JSON.writeValueAsString(v);
        return v instanceof String && json.length() >= 2 ? json.substring(1, json.length() - 1) : json;
    }

    private static URI buildUri(String baseUrl, String path) {
        if (!StringUtils.hasText(baseUrl)) {
            throw new BusinessRuleException("REST datasource has no base URL");
        }
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String p = path.isEmpty() || path.startsWith("/") || path.startsWith("?") ? path : "/" + path;
        try {
            return URI.create(base + p);
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Invalid REST URL: " + e.getMessage());
        }
    }

    private RestClient client(int readTimeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(connectTimeoutSeconds));
        factory.setReadTimeout(Duration.ofSeconds(readTimeoutSeconds));
        return builder.clone().requestFactory(factory).build();
    }

    static QueryResultResponse toResult(String body, int rowLimit, long durationMs) {
        Object parsed;
        try {
            parsed = body == null || body.isBlank() ? null : JSON.readValue(body, Object.class);
        } catch (JacksonException e) {
            parsed = body;
        }
        List<Object> items;
        if (parsed instanceof List<?> list) {
            items = new ArrayList<>(list);
        } else if (parsed == null) {
            items = List.of();
        } else {
            items = List.of(parsed);
        }
        boolean truncated = items.size() > rowLimit;
        if (truncated) {
            items = items.subList(0, rowLimit);
        }
        LinkedHashSet<String> columns = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object item : items) {
            Map<String, Object> row = new LinkedHashMap<>();
            if (item instanceof Map<?, ?> map) {
                map.forEach((k, v) -> row.put(String.valueOf(k), v));
            } else {
                row.put("value", item);
            }
            columns.addAll(row.keySet());
            rows.add(row);
        }
        return new QueryResultResponse(List.copyOf(columns), rows, rows.size(), durationMs, truncated);
    }
}
