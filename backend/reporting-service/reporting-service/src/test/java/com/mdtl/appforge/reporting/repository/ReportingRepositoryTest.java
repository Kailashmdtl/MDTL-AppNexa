package com.mdtl.appforge.reporting.repository;

import com.mdtl.appforge.reporting.entity.AuditLogEntity;
import com.mdtl.appforge.reporting.entity.DashboardEntity;
import com.mdtl.appforge.reporting.entity.ReportEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class ReportingRepositoryTest {

    @Autowired
    private ReportRepository reports;
    @Autowired
    private DashboardRepository dashboards;
    @Autowired
    private AuditLogRepository audit;

    @Test
    void reportSearchAndJsonRoundTrip() {
        ReportEntity r = report("t1", 1L, "Monthly Sales");
        r.setDefinitionJson("{\"columns\":[{\"field\":\"a\"}]}".repeat(200));
        reports.save(r);
        reports.save(report("t1", 2L, "Stock"));
        reports.save(report("t2", 1L, "Monthly Sales"));

        assertThat(reports.search("t1", null, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(reports.search("t1", 1L, "SALES", PageRequest.of(0, 10)).getContent())
                .extracting(ReportEntity::getName).containsExactly("Monthly Sales");
        assertThat(reports.existsByTenantIdAndApplicationIdAndName("t1", 1L, "Monthly Sales")).isTrue();
        assertThat(reports.findByIdAndTenantId(r.getId(), "t2")).isEmpty();
        assertThat(reports.findByIdAndTenantId(r.getId(), "t1").orElseThrow().getDefinitionJson()).hasSize(r.getDefinitionJson().length()).hasSizeGreaterThan(4000);
    }

    @Test
    void dashboardSearch() {
        DashboardEntity d = new DashboardEntity();
        d.setTenantId("t1");
        d.setApplicationId(1L);
        d.setName("Ops");
        d.setLayoutJson("{\"widgets\":[]}");
        dashboards.save(d);
        assertThat(dashboards.search("t1", 1L, "op", PageRequest.of(0, 5)).getTotalElements()).isEqualTo(1);
        assertThat(d.getCreatedAt()).isNotNull();
    }

    @Test
    void auditFilters() {
        Instant t0 = Instant.parse("2026-01-01T00:00:00Z");
        audit.save(event("t1", "u1", "CREATE", "App", "1", t0));
        audit.save(event("t1", "u2", "DELETE", "App", "1", t0.plusSeconds(60)));
        audit.save(event("t1", "u1", "CREATE", "Page", "5", t0.plusSeconds(120)));
        audit.save(event("t2", "u1", "CREATE", "App", "1", t0));

        var page = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "occurredAt"));
        assertThat(audit.findAll(AuditLogRepository.filter("t1", null, null, null, null, null, null), page)
                .getTotalElements()).isEqualTo(3);
        assertThat(audit.findAll(AuditLogRepository.filter("t1", "u1", "CREATE", null, null, null, null), page)
                .getContent()).extracting(AuditLogEntity::getEntityType).containsExactly("Page", "App");
        assertThat(audit.findAll(AuditLogRepository.filter("t1", null, null, "App", "1", t0.plusSeconds(30),
                t0.plusSeconds(90)), page).getContent()).extracting(AuditLogEntity::getActor).containsExactly("u2");
    }

    private static ReportEntity report(String tenant, Long app, String name) {
        ReportEntity r = new ReportEntity();
        r.setTenantId(tenant);
        r.setApplicationId(app);
        r.setName(name);
        r.setQueryId(1L);
        return r;
    }

    private static AuditLogEntity event(String tenant, String actor, String action, String type, String id,
                                        Instant at) {
        AuditLogEntity e = new AuditLogEntity();
        e.setTenantId(tenant);
        e.setActor(actor);
        e.setAction(action);
        e.setEntityType(type);
        e.setEntityId(id);
        e.setOccurredAt(at);
        return e;
    }
}
