package com.mdtl.appforge.tenant.repository;

import com.mdtl.appforge.tenant.constants.MemberRole;
import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.entity.TenantEntity;
import com.mdtl.appforge.tenant.entity.WorkspaceEntity;
import com.mdtl.appforge.tenant.entity.WorkspaceMemberEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class TenantRepositoryTest {

    @Autowired
    private TenantRepository tenants;
    @Autowired
    private WorkspaceRepository workspaces;
    @Autowired
    private WorkspaceMemberRepository members;

    @Test
    void defaultTenantIsSeeded() {
        TenantEntity t = tenants.findByCode("default").orElseThrow();
        assertThat(t.getStatus()).isEqualTo(TenantStatus.ACTIVE);
        assertThat(t.getTimezone()).isEqualTo("UTC");
    }

    @Test
    void tenantSearchByStatusAndText() {
        TenantEntity acme = new TenantEntity();
        acme.setCode("acme");
        acme.setName("Acme Corp");
        acme.setStatus(TenantStatus.SUSPENDED);
        tenants.save(acme);

        assertThat(tenants.search(TenantStatus.SUSPENDED, null, PageRequest.of(0, 10)).getContent())
                .extracting(TenantEntity::getCode).containsExactly("acme");
        assertThat(tenants.search(null, "CORP", PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
        assertThat(tenants.search(null, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
    }

    @Test
    void workspacesAreScopedByTenantAndMembersQueryable() {
        WorkspaceEntity w = workspaces.save(ws("t1", "Sales", "sales"));
        workspaces.save(ws("t2", "Sales", "sales"));
        workspaces.save(ws("t1", "Finance", "finance"));

        assertThat(workspaces.search("t1", null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(workspaces.search("t1", "fin", PageRequest.of(0, 10)).getContent())
                .extracting(WorkspaceEntity::getSlug).containsExactly("finance");
        assertThat(workspaces.existsByTenantIdAndSlugAndIdNot("t1", "sales", w.getId())).isFalse();
        assertThat(workspaces.countByTenantId("t2")).isEqualTo(1);
        assertThat(workspaces.findByIdAndTenantId(w.getId(), "t2")).isEmpty();

        WorkspaceMemberEntity m = new WorkspaceMemberEntity();
        m.setWorkspaceId(w.getId());
        m.setUserId("u1");
        m.setRole(MemberRole.ADMIN);
        members.save(m);
        assertThat(members.countByWorkspaceIdAndRole(w.getId(), MemberRole.ADMIN)).isEqualTo(1);
        assertThat(members.findByWorkspaceIdAndUserId(w.getId(), "u1")).isPresent();
        members.deleteByWorkspaceId(w.getId());
        assertThat(members.findByWorkspaceIdOrderByIdAsc(w.getId())).isEmpty();
    }

    private static WorkspaceEntity ws(String tenant, String name, String slug) {
        WorkspaceEntity e = new WorkspaceEntity();
        e.setTenantId(tenant);
        e.setName(name);
        e.setSlug(slug);
        return e;
    }
}
