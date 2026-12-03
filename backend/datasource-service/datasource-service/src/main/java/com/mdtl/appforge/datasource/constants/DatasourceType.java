package com.mdtl.appforge.datasource.constants;

/** Supported datasource kinds. H2 is internal (tests only) and rejected unless appforge.datasource.allow-h2=true. */
public enum DatasourceType {
    SQLSERVER(1433), POSTGRESQL(5432), MYSQL(3306), REST_API(0), H2(0);

    private final int defaultPort;

    DatasourceType(int defaultPort) {
        this.defaultPort = defaultPort;
    }

    public int defaultPort() {
        return defaultPort;
    }

    public boolean isJdbc() {
        return this != REST_API;
    }
}
