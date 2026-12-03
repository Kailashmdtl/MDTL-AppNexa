package com.mdtl.appforge.integration.service.impl;

import com.mdtl.appforge.integration.client.OutboundHttpClient;
import com.mdtl.appforge.integration.constants.AuthType;
import com.mdtl.appforge.integration.dto.request.ConnectorCallRequest;
import com.mdtl.appforge.integration.dto.request.ConnectorRequest;
import com.mdtl.appforge.integration.dto.response.ConnectorCallResponse;
import com.mdtl.appforge.integration.dto.response.ConnectorResponse;
import com.mdtl.appforge.integration.dto.response.PageResponse;
import com.mdtl.appforge.integration.entity.ConnectorEntity;
import com.mdtl.appforge.integration.exception.BusinessRuleException;
import com.mdtl.appforge.integration.exception.DuplicateResourceException;
import com.mdtl.appforge.integration.exception.ResourceNotFoundException;
import com.mdtl.appforge.integration.mapper.IntegrationMapper;
import com.mdtl.appforge.integration.mapper.JsonCodec;
import com.mdtl.appforge.integration.repository.ConnectorRepository;
import com.mdtl.appforge.integration.security.CryptoService;
import com.mdtl.appforge.integration.security.CurrentUser;
import com.mdtl.appforge.integration.service.ConnectorService;
import com.mdtl.appforge.integration.validation.UrlGuard;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
@Transactional
public class ConnectorServiceImpl implements ConnectorService {

    private static final String DEFAULT_API_KEY_HEADER = "X-API-Key";
    private static final Pattern HEADER_NAME = Pattern.compile("[A-Za-z0-9-]{1,100}");

    private final ConnectorRepository repository;
    private final IntegrationMapper mapper;
    private final JsonCodec json;
    private final CryptoService crypto;
    private final UrlGuard urlGuard;
    private final OutboundHttpClient http;
    private final CurrentUser currentUser;

    public ConnectorServiceImpl(ConnectorRepository repository, IntegrationMapper mapper, JsonCodec json,
                                CryptoService crypto, UrlGuard urlGuard, OutboundHttpClient http,
                                CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.json = json;
        this.crypto = crypto;
        this.urlGuard = urlGuard;
        this.http = http;
        this.currentUser = currentUser;
    }

    @Override
    public ConnectorResponse create(String tenantId, ConnectorRequest request) {
        String name = request.name().trim();
        if (repository.existsByTenantIdAndName(tenantId, name)) {
            throw new DuplicateResourceException("A connector named '" + name + "' already exists");
        }
        ConnectorEntity e = new ConnectorEntity();
        e.setTenantId(tenantId);
        e.setCreatedBy(currentUser.id());
        apply(e, request, name);
        return mapper.toResponse(repository.save(e));
    }

    @Override
    @Transactional(readOnly = true)
    public ConnectorResponse get(String tenantId, Long id) {
        return mapper.toResponse(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ConnectorResponse> list(String tenantId, Pageable pageable) {
        return PageResponse.of(repository.findByTenantId(tenantId, pageable), mapper::toResponse);
    }

    @Override
    public ConnectorResponse update(String tenantId, Long id, ConnectorRequest request) {
        ConnectorEntity e = find(tenantId, id);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndNameAndIdNot(tenantId, name, id)) {
            throw new DuplicateResourceException("A connector named '" + name + "' already exists");
        }
        apply(e, request, name);
        e.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.save(e));
    }

    @Override
    public void delete(String tenantId, Long id) {
        repository.delete(find(tenantId, id));
    }

    @Override
    @Transactional(readOnly = true)
    public ConnectorCallResponse call(String tenantId, Long id, ConnectorCallRequest request) {
        ConnectorEntity c = find(tenantId, id);
        URI uri = buildUri(c.getBaseUrl(), request.path(), request.query());
        urlGuard.check(uri.toString());

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Accept", "application/json");
        String body = null;
        if (request.body() != null && !"GET".equals(request.method()) && !"DELETE".equals(request.method())) {
            body = json.write(request.body());
            headers.put("Content-Type", "application/json");
        }
        addAuth(c, headers);

        long start = System.nanoTime();
        OutboundHttpClient.HttpResult r;
        try {
            r = http.exchange(request.method(), uri, headers, body);
        } catch (RuntimeException ex) {
            throw new BusinessRuleException("Connector call failed: " + ex.getClass().getSimpleName()
                    + (ex.getMessage() == null ? "" : ": " + ex.getMessage()));
        }
        return new ConnectorCallResponse(r.status(), r.contentType(), r.body(), (System.nanoTime() - start) / 1_000_000);
    }

    /** Appends path + query to the base URL; the result must stay on the connector's scheme, host and port. */
    static URI buildUri(String baseUrl, String path, Map<String, String> query) {
        String p = path == null ? "" : path.trim();
        if (!p.isEmpty() && (!p.startsWith("/") || p.startsWith("//") || p.contains("..") || p.contains("\\")
                || p.contains("://") || p.contains("@") || p.contains("?") || p.contains("#"))) {
            throw new BusinessRuleException("path must start with '/' and may not contain '..', '?', '#', '@' or a scheme");
        }
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        UriComponentsBuilder b = UriComponentsBuilder.fromUriString(base + p);
        if (query != null) {
            query.forEach((k, v) -> {
                if (StringUtils.hasText(k)) {
                    b.queryParam(k, v);
                }
            });
        }
        URI uri = b.encode().build().toUri();
        URI baseUri = URI.create(base);
        if (!Objects.equals(uri.getHost(), baseUri.getHost()) || uri.getPort() != baseUri.getPort()
                || !Objects.equals(uri.getScheme(), baseUri.getScheme())) {
            throw new BusinessRuleException("path must not change the connector host");
        }
        return uri;
    }

    private void addAuth(ConnectorEntity c, Map<String, String> headers) {
        String secret = c.getSecretEnc() == null ? null : crypto.decrypt(c.getSecretEnc());
        switch (c.getAuthType()) {
            case NONE -> {
            }
            case API_KEY -> headers.put(StringUtils.hasText(c.getAuthHeader()) ? c.getAuthHeader()
                    : DEFAULT_API_KEY_HEADER, Objects.requireNonNullElse(secret, ""));
            case BEARER -> headers.put("Authorization", "Bearer " + Objects.requireNonNullElse(secret, ""));
            case BASIC -> headers.put("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                    (Objects.requireNonNullElse(c.getUsername(), "") + ":" + Objects.requireNonNullElse(secret, ""))
                            .getBytes(StandardCharsets.UTF_8)));
        }
    }

    private void apply(ConnectorEntity e, ConnectorRequest r, String name) {
        String baseUrl = r.baseUrl().trim();
        URI uri = urlGuard.check(baseUrl);
        if (uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new BusinessRuleException("baseUrl must not contain a query or fragment");
        }
        if (r.authType() == AuthType.API_KEY && StringUtils.hasText(r.authHeader())
                && !HEADER_NAME.matcher(r.authHeader()).matches()) {
            throw new BusinessRuleException("Invalid authHeader");
        }
        if (r.authType() == AuthType.BASIC && !StringUtils.hasText(r.username())) {
            throw new BusinessRuleException("username is required for BASIC auth");
        }
        e.setApplicationId(r.applicationId());
        e.setName(name);
        e.setBaseUrl(baseUrl);
        e.setAuthType(r.authType());
        e.setAuthHeader(r.authType() == AuthType.API_KEY ? r.authHeader() : null);
        e.setUsername(r.authType() == AuthType.BASIC ? r.username() : null);
        if (r.authType() == AuthType.NONE) {
            e.setSecretEnc(null);
        } else if (StringUtils.hasText(r.secret())) {
            e.setSecretEnc(crypto.encrypt(r.secret()));
        } else if (e.getSecretEnc() == null) {
            throw new BusinessRuleException("secret is required for auth type " + r.authType());
        }
    }

    private ConnectorEntity find(String tenantId, Long id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Connector", id));
    }
}
