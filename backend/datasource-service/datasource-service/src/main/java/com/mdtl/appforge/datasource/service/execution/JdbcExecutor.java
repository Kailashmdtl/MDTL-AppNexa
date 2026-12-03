package com.mdtl.appforge.datasource.service.execution;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.dto.request.QueryParameter;
import com.mdtl.appforge.datasource.dto.response.QueryResultResponse;
import com.mdtl.appforge.datasource.dto.response.SchemaResponse;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import com.mdtl.appforge.datasource.exception.BusinessRuleException;
import com.mdtl.appforge.datasource.exception.QueryExecutionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.sql.*;
import java.util.*;

/** Opens JDBC connections to user datasources and runs parameterised statements (PreparedStatement only). */
@Component
public class JdbcExecutor {

    private static final int MAX_SCHEMA_TABLES = 500;
    private static final Set<String> SYSTEM_SCHEMAS = Set.of("INFORMATION_SCHEMA", "SYS", "PG_CATALOG",
            "MYSQL", "PERFORMANCE_SCHEMA");

    private final int connectTimeoutSeconds;
    private final boolean allowH2;

    public JdbcExecutor(@Value("${appforge.datasource.connect-timeout-seconds:5}") int connectTimeoutSeconds,
                        @Value("${appforge.datasource.allow-h2:false}") boolean allowH2) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
        this.allowH2 = allowH2;
    }

    public String jdbcUrl(DatasourceEntity ds) {
        DatasourceType type = ds.getType();
        int port = ds.getPort() != null ? ds.getPort() : type.defaultPort();
        String db = ds.getDatabaseName() == null ? "" : ds.getDatabaseName();
        String extra = StringUtils.hasText(ds.getExtraParams()) ? ds.getExtraParams().trim() : null;
        return switch (type) {
            case SQLSERVER -> "jdbc:sqlserver://" + ds.getHost() + ":" + port
                    + (db.isEmpty() ? "" : ";databaseName=" + db)
                    + ";loginTimeout=" + connectTimeoutSeconds + (extra == null ? "" : ";" + extra);
            case POSTGRESQL -> "jdbc:postgresql://" + ds.getHost() + ":" + port + "/" + db
                    + "?connectTimeout=" + connectTimeoutSeconds + (extra == null ? "" : "&" + extra);
            case MYSQL -> "jdbc:mysql://" + ds.getHost() + ":" + port + "/" + db
                    + "?connectTimeout=" + (connectTimeoutSeconds * 1000) + (extra == null ? "" : "&" + extra);
            case H2 -> {
                if (!allowH2) {
                    throw new BusinessRuleException("Datasource type H2 is internal and not enabled");
                }
                yield "jdbc:h2:" + db + (extra == null ? "" : ";" + extra);
            }
            case REST_API -> throw new BusinessRuleException("REST_API datasources have no JDBC connection");
        };
    }

    public Connection open(DatasourceEntity ds, String password) throws SQLException {
        Properties props = new Properties();
        if (ds.getUsername() != null) {
            props.setProperty("user", ds.getUsername());
        }
        if (password != null) {
            props.setProperty("password", password);
        }
        DriverManager.setLoginTimeout(connectTimeoutSeconds);
        return DriverManager.getConnection(jdbcUrl(ds), props);
    }

    /** Opens and validates a connection; returns the database product name and version. */
    public String test(DatasourceEntity ds, String password) throws SQLException {
        try (Connection c = open(ds, password)) {
            if (!c.isValid(connectTimeoutSeconds)) {
                throw new SQLException("Connection is not valid");
            }
            DatabaseMetaData md = c.getMetaData();
            return md.getDatabaseProductName() + " " + md.getDatabaseProductVersion();
        }
    }

    public QueryResultResponse execute(DatasourceEntity ds, String password, String sqlTemplate,
                                       List<QueryParameter> definitions, Map<String, Object> values,
                                       int rowLimit, int timeoutSeconds) {
        SqlTemplate.ParsedSql parsed = SqlTemplate.parse(sqlTemplate);
        if (ds.isReadOnly() && !SqlTemplate.isReadOnlyStatement(parsed.sql())) {
            throw new BusinessRuleException("Datasource is read-only: only a single SELECT statement is allowed");
        }
        ParameterResolver resolver = new ParameterResolver(definitions, values);
        List<Object> bound = parsed.parameterNames().stream().map(resolver::resolve).toList();

        long start = System.nanoTime();
        try (Connection c = open(ds, password)) {
            if (ds.isReadOnly()) {
                c.setReadOnly(true);
            }
            try (PreparedStatement ps = c.prepareStatement(parsed.sql())) {
                ps.setQueryTimeout(timeoutSeconds);
                ps.setMaxRows(rowLimit + 1);
                for (int i = 0; i < bound.size(); i++) {
                    Object v = bound.get(i);
                    if (v == null) {
                        ps.setNull(i + 1, Types.NULL);
                    } else {
                        ps.setObject(i + 1, v);
                    }
                }
                if (!ps.execute()) {
                    int updated = ps.getUpdateCount();
                    return new QueryResultResponse(List.of(), List.of(), Math.max(updated, 0), elapsed(start), false);
                }
                try (ResultSet rs = ps.getResultSet()) {
                    return read(rs, rowLimit, start);
                }
            }
        } catch (SQLException e) {
            throw new QueryExecutionException("Query failed: " + e.getMessage(), e);
        }
    }

    public SchemaResponse schema(DatasourceEntity ds, String password) {
        try (Connection c = open(ds, password)) {
            DatabaseMetaData md = c.getMetaData();
            Map<String, SchemaResponse.TableInfo> tables = new LinkedHashMap<>();
            try (ResultSet rs = md.getTables(c.getCatalog(), null, "%", null)) {
                while (rs.next() && tables.size() < MAX_SCHEMA_TABLES) {
                    String schema = rs.getString("TABLE_SCHEM");
                    String type = rs.getString("TABLE_TYPE");
                    if (type == null || type.toUpperCase(Locale.ROOT).contains("SYSTEM")
                            || (schema != null && SYSTEM_SCHEMAS.contains(schema.toUpperCase(Locale.ROOT)))) {
                        continue;
                    }
                    String name = rs.getString("TABLE_NAME");
                    tables.put(schema + "." + name, new SchemaResponse.TableInfo(schema, name, type, new ArrayList<>()));
                }
            }
            for (SchemaResponse.TableInfo t : tables.values()) {
                try (ResultSet rs = md.getColumns(c.getCatalog(), t.schema(), t.name(), "%")) {
                    while (rs.next()) {
                        t.columns().add(new SchemaResponse.ColumnInfo(rs.getString("COLUMN_NAME"),
                                rs.getString("TYPE_NAME"), rs.getInt("COLUMN_SIZE"),
                                rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls));
                    }
                }
            }
            return new SchemaResponse(List.copyOf(tables.values()));
        } catch (SQLException e) {
            throw new QueryExecutionException("Schema read failed: " + e.getMessage(), e);
        }
    }

    private static QueryResultResponse read(ResultSet rs, int rowLimit, long start) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int count = md.getColumnCount();
        List<String> columns = new ArrayList<>(count);
        Set<String> seen = new HashSet<>();
        for (int i = 1; i <= count; i++) {
            String label = md.getColumnLabel(i);
            String unique = label;
            for (int k = 2; !seen.add(unique); k++) {
                unique = label + "_" + k;
            }
            columns.add(unique);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        boolean truncated = false;
        while (rs.next()) {
            if (rows.size() == rowLimit) {
                truncated = true;
                break;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= count; i++) {
                row.put(columns.get(i - 1), toJsonValue(rs.getObject(i)));
            }
            rows.add(row);
        }
        return new QueryResultResponse(columns, rows, rows.size(), elapsed(start), truncated);
    }

    static Object toJsonValue(Object v) throws SQLException {
        if (v == null || v instanceof String || v instanceof Number || v instanceof Boolean) {
            return v;
        }
        if (v instanceof Timestamp ts) {
            return ts.toLocalDateTime().toString();
        }
        if (v instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        if (v instanceof Clob clob) {
            return clob.getSubString(1, (int) Math.min(clob.length(), Integer.MAX_VALUE));
        }
        if (v instanceof byte[] bytes) {
            return Base64.getEncoder().encodeToString(bytes);
        }
        if (v instanceof Blob blob) {
            return Base64.getEncoder().encodeToString(blob.getBytes(1, (int) Math.min(blob.length(), Integer.MAX_VALUE)));
        }
        return v.toString();
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
