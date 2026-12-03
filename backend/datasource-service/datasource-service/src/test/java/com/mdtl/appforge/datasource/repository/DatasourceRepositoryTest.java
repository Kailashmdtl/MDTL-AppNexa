package com.mdtl.appforge.datasource.repository;

import com.mdtl.appforge.datasource.constants.DatasourceType;
import com.mdtl.appforge.datasource.entity.DatasourceEntity;
import com.mdtl.appforge.datasource.entity.QueryEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class DatasourceRepositoryTest {

    @Autowired
    private DatasourceRepository datasources;
    @Autowired
    private QueryRepository queries;

    @Test
    void searchFiltersByTenantTypeAndName() {
        datasources.save(ds("r1", "Sales DB", DatasourceType.SQLSERVER));
        datasources.save(ds("r1", "CRM API", DatasourceType.REST_API));
        datasources.save(ds("r2", "Sales Copy", DatasourceType.SQLSERVER));

        assertThat(datasources.search("r1", null, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(datasources.search("r1", DatasourceType.REST_API, null, PageRequest.of(0, 10)).getContent())
                .extracting(DatasourceEntity::getName).containsExactly("CRM API");
        assertThat(datasources.search("r1", null, "sales", PageRequest.of(0, 10)).getContent())
                .extracting(DatasourceEntity::getName).containsExactly("Sales DB");
        assertThat(datasources.existsByTenantIdAndName("r2", "Sales DB")).isFalse();
    }

    @Test
    void queriesByApplicationAndDatasource() {
        DatasourceEntity d = datasources.save(ds("r3", "Main", DatasourceType.POSTGRESQL));
        QueryEntity q = new QueryEntity();
        q.setTenantId("r3");
        q.setDatasourceId(d.getId());
        q.setApplicationId(5L);
        q.setName("getUsers");
        q.setSqlText("select 1");
        q.setParametersJson("[{\"name\":\"id\",\"type\":\"number\",\"defaultValue\":1,\"required\":false}]");
        QueryEntity saved = queries.save(q);

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(queries.existsByDatasourceId(d.getId())).isTrue();
        assertThat(queries.search("r3", 5L, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(queries.search("r3", 6L, null, PageRequest.of(0, 10)).getTotalElements()).isZero();
        assertThat(queries.existsByTenantIdAndApplicationIdAndName("r3", 5L, "getUsers")).isTrue();
    }

    private static DatasourceEntity ds(String tenant, String name, DatasourceType type) {
        DatasourceEntity e = new DatasourceEntity();
        e.setTenantId(tenant);
        e.setName(name);
        e.setType(type);
        e.setHost("db.local");
        e.setHeadersJson("{\"Accept\":\"application/json\"}");
        return e;
    }
}
