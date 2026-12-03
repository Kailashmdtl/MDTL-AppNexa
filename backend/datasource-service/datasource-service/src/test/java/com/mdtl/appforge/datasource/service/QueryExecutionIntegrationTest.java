package com.mdtl.appforge.datasource.service;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.*;
import com.mdtl.appforge.datasource.dto.response.*;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.repository.DatasourceRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses a second in-memory H2 database as the user's datasource, and a JDK HTTP server as a REST API. */
@SpringBootTest
class QueryExecutionIntegrationTest {

    private static final String TARGET_DB = "mem:dstarget;DB_CLOSE_DELAY=-1";
    private static Connection keepAlive;
    private static HttpServer http;
    private static final AtomicReference<String> lastRequest = new AtomicReference<>();
    private static final AtomicReference<String> lastApiKey = new AtomicReference<>();

    @Autowired
    private DatasourceService datasources;
    @Autowired
    private QueryService queries;
    @Autowired
    private DatasourceRepository datasourceRepository;

    @BeforeAll
    static void setUpTargets() throws Exception {
        keepAlive = DriverManager.getConnection("jdbc:h2:" + TARGET_DB, "sa", "");
        try (Statement s = keepAlive.createStatement()) {
            s.execute("create table if not exists employees (id int primary key, name varchar(50), salary int)");
            s.execute("delete from employees");
            s.execute("create user if not exists hruser password 's3cret' admin");
            for (int i = 1; i <= 30; i++) {
                s.execute("insert into employees values (" + i + ", 'emp" + i + "', " + (i * 100) + ")");
            }
        }
        http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        http.createContext("/", ex -> {
            lastRequest.set(ex.getRequestMethod() + " " + ex.getRequestURI().getRawPath()
                    + (ex.getRequestURI().getRawQuery() == null ? "" : "?" + ex.getRequestURI().getRawQuery()));
            lastApiKey.set(ex.getRequestHeaders().getFirst("X-Api-Key"));
            byte[] body = "[{\"id\":1,\"name\":\"a\"},{\"id\":2,\"name\":\"b\"}]".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        http.start();
    }

    @AfterAll
    static void tearDown() throws Exception {
        keepAlive.close();
        http.stop(0);
    }

    @Test
    void selectWithNamedParamsRowLimitAndSecretMasked() {
        String tenant = tenant();
        DatasourceResponse ds = datasources.create(tenant, h2("hr", false, "s3cret", "hruser"));
        assertThat(ds.secret()).isEqualTo("******");
        assertThat(ds.hasSecret()).isTrue();
        String stored = datasourceRepository.findById(ds.id()).orElseThrow().getSecretEncrypted();
        assertThat(stored).isNotBlank().doesNotContain("s3cret");

        QueryResponse q = queries.create(tenant, new QueryRequest(ds.id(), 10L, "highEarners",
                "select id, name, salary from employees where salary >= {{min}} and name <> {{skip}} order by id",
                null, List.of(new QueryParameter("min", "number", 0, false),
                new QueryParameter("skip", "string", "", false)), true, 5));

        QueryResultResponse r = queries.execute(tenant, q.id(),
                new ExecuteQueryRequest(Map.of("min", "2500", "skip", "emp26' or '1'='1"), null));
        assertThat(r.columns()).containsExactly("ID", "NAME", "SALARY");
        assertThat(r.rowCount()).isEqualTo(6);
        assertThat(r.rows().get(0)).containsEntry("ID", 25).containsEntry("NAME", "emp25");
        assertThat(r.truncated()).isFalse();

        QueryResultResponse limited = queries.execute(tenant, q.id(), new ExecuteQueryRequest(Map.of(), 4));
        assertThat(limited.rowCount()).isEqualTo(4);
        assertThat(limited.truncated()).isTrue();
    }

    @Test
    void readOnlyDatasourceRejectsWrites() {
        String tenant = tenant();
        DatasourceResponse ds = datasources.create(tenant, h2("ro", true, null));
        assertThatThrownBy(() -> queries.create(tenant, new QueryRequest(ds.id(), 1L, "wipe",
                "delete from employees", null, null, false, null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("read-only");
    }

    @Test
    void writableDatasourceReturnsUpdateCount() {
        String tenant = tenant();
        DatasourceResponse ds = datasources.create(tenant, h2("rw", false, null));
        QueryResponse q = queries.create(tenant, new QueryRequest(ds.id(), 1L, "raise",
                "update employees set salary = salary where id = {{id}}", null, null, false, null));
        QueryResultResponse r = queries.execute(tenant, q.id(), new ExecuteQueryRequest(Map.of("id", 3), null));
        assertThat(r.rowCount()).isEqualTo(1);
        assertThat(r.rows()).isEmpty();
    }

    @Test
    void testConnectionAndSchema() {
        String tenant = tenant();
        DatasourceResponse ds = datasources.create(tenant, h2("meta", false, null));
        ConnectionTestResponse t = datasources.testConnection(tenant, ds.id());
        assertThat(t.success()).isTrue();
        assertThat(t.message()).contains("H2");

        SchemaResponse schema = datasources.schema(tenant, ds.id());
        SchemaResponse.TableInfo emp = schema.tables().stream()
                .filter(x -> x.name().equalsIgnoreCase("employees")).findFirst().orElseThrow();
        assertThat(emp.columns()).extracting(SchemaResponse.ColumnInfo::name)
                .containsExactly("ID", "NAME", "SALARY");
    }

    @Test
    void badConnectionReportsFailure() {
        String tenant = tenant();
        DatasourceResponse ds = datasources.create(tenant, new DatasourceRequest("dead", DatasourceType.POSTGRESQL,
                "127.0.0.1", 1, "x", "u", null, null, null, null, "pw", false));
        ConnectionTestResponse t = datasources.testConnection(tenant, ds.id());
        assertThat(t.success()).isFalse();
    }

    @Test
    void restQuerySubstitutesUrlEncodedParamsAndSendsApiKey() {
        String tenant = tenant();
        String base = "http://127.0.0.1:" + http.getAddress().getPort() + "/api";
        DatasourceResponse ds = datasources.create(tenant, new DatasourceRequest("crm", DatasourceType.REST_API,
                null, null, null, null, null, base, Map.of("Accept", "application/json"), "X-Api-Key", "key-123", false));
        QueryResponse q = queries.create(tenant, new QueryRequest(ds.id(), 1L, "customers", null,
                new RestConfig("GET", "/customers/{{city}}?q={{q}}", null, null), null, false, 5));

        QueryResultResponse r = queries.execute(tenant, q.id(),
                new ExecuteQueryRequest(Map.of("city", "New York/NY", "q", "a&b=c"), null));
        assertThat(lastRequest.get()).isEqualTo("GET /api/customers/New%20York%2FNY?q=a%26b%3Dc");
        assertThat(lastApiKey.get()).isEqualTo("key-123");
        assertThat(r.columns()).containsExactly("id", "name");
        assertThat(r.rowCount()).isEqualTo(2);

        assertThat(datasources.testConnection(tenant, ds.id()).success()).isTrue();
    }

    private static DatasourceRequest h2(String name, boolean readOnly, String secret) {
        return h2(name, readOnly, secret, "sa");
    }

    private static DatasourceRequest h2(String name, boolean readOnly, String secret, String user) {
        return new DatasourceRequest(name, DatasourceType.H2, null, null, TARGET_DB, user, null, null, null, null,
                secret, readOnly);
    }

    private static String tenant() {
        return "t-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
