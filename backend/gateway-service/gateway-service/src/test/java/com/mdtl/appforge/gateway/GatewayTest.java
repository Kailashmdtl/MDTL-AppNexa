package com.mdtl.appforge.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real gateway in front of a stub service that answers with the path and headers it received. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayTest {

    private static final String SECRET = UUID.randomUUID() + "" + UUID.randomUUID();
    private static final HttpServer STUB = stub();

    @LocalServerPort
    private int port;

    private static HttpServer stub() {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            s.createContext("/", ex -> {
                byte[] body = (ex.getRequestURI() + "|" + ex.getRequestHeaders().get("X-Tenant-Id") + "|"
                        + ex.getRequestHeaders().get("X-Forwarded-For") + "|" + ex.getRequestHeaders().get("Origin"))
                        .getBytes(StandardCharsets.UTF_8);
                ex.sendResponseHeaders(200, body.length);
                ex.getResponseBody().write(body);
                ex.close();
            });
            s.start();
            return s;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String url = "http://localhost:" + STUB.getAddress().getPort();
        r.add("APPFORGE_JWT_SECRET", () -> SECRET);
        for (String s : List.of("IDENTITY", "TENANT", "APPLICATION", "RUNTIME")) {
            r.add("APPFORGE_" + s + "_URL", () -> url);
        }
    }

    @AfterAll
    static void stop() {
        STUB.stop(0);
    }

    @Test
    void replacesTenantHeaderWithTheTenantOfTheToken() throws Exception {
        HttpResponse<String> r = get("/application/api/v1/applications?size=5", token("acme"),
                "X-Tenant-Id", "victim", "X-Forwarded-For", "6.6.6.6", "Origin", "http://localhost:4200");

        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).startsWith("/api/v1/applications?size=5|[acme]|").endsWith("|null")
                .doesNotContain("victim", "6.6.6.6").contains("127.0.0.1");
        assertThat(r.headers().allValues("Access-Control-Allow-Origin")).containsExactly("http://localhost:4200");
    }

    @Test
    void refusesMissingOrForeignTokens() throws Exception {
        assertThat(get("/application/api/v1/applications", null).statusCode()).isEqualTo(401);
        assertThat(get("/application/api/v1/applications", "not-a-token").statusCode()).isEqualTo(401);
        String member = encode(JwtClaimsSet.builder().subject("1").claim("tenant", "acme")
                .expiresAt(Instant.now().plusSeconds(60)).build());
        assertThat(get("/application/api/v1/applications", member).statusCode()).isEqualTo(401);
    }

    @Test
    void publicPathsNeedNoTokenAndKeepTheirTenant() throws Exception {
        assertThat(get("/identity/api/v1/auth/login", null, "X-Tenant-Id", "acme").body())
                .startsWith("/api/v1/auth/login|[acme]|");
        assertThat(get("/runtime/api/v1/public/sites/shop", null).statusCode()).isEqualTo(200);
        assertThat(get("/application/actuator/health", null).statusCode()).isEqualTo(200);
    }

    @Test
    void onlyThePlatformTenantManagesTenants() throws Exception {
        assertThat(get("/tenant/api/v1/tenants", token("acme")).statusCode()).isEqualTo(403);
        assertThat(get("/tenant/api/v1/tenants/1", token("acme")).statusCode()).isEqualTo(403);
        assertThat(get("/tenant/api/v1/workspaces", token("acme")).statusCode()).isEqualTo(200);
        assertThat(get("/tenant/api/v1/tenants", token("default")).statusCode()).isEqualTo(200);
    }

    @Test
    void refusesPathsThatHideTheirTarget() throws Exception {
        for (String p : List.of("/tenant/api/v1//tenants", "/tenant/api/v1/%74enants", "/tenant/api/v1/tenants;x",
                "/tenant/api/v1/x/%2e%2e/tenants")) {
            assertThat(get(p, token("acme")).statusCode()).as(p).isEqualTo(400);
        }
    }

    private static String token(String tenant) {
        return encode(JwtClaimsSet.builder().subject("7").claim("tenant", tenant).claim("username", "jane")
                .claim("roles", List.of("ADMIN")).expiresAt(Instant.now().plusSeconds(60)).build());
    }

    private static String encode(JwtClaimsSet claims) {
        SecretKeySpec key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build()
                .encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private HttpResponse<String> get(String path, String token, String... headers) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (headers.length > 0) {
            b.headers(headers);
        }
        return HttpClient.newHttpClient().send(b.build(), HttpResponse.BodyHandlers.ofString());
    }
}
