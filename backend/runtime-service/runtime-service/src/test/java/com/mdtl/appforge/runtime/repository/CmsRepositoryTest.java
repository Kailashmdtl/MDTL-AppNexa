package com.mdtl.appforge.runtime.repository;

import com.mdtl.appforge.runtime.entity.CollectionEntity;
import com.mdtl.appforge.runtime.entity.SiteMemberEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** V3 migration on H2 (MSSQL mode): runtime_collections and runtime_site_members. */
@SpringBootTest
@Transactional
class CmsRepositoryTest {

    @Autowired
    private CollectionRepository collections;
    @Autowired
    private SiteMemberRepository members;

    @Test
    void collectionKeyIsUniquePerApp() {
        collections.saveAndFlush(collection(1L, "posts"));
        collections.saveAndFlush(collection(1L, "authors"));
        collections.saveAndFlush(collection(2L, "posts"));

        assertThat(collections.findByTenantIdAndAppIdOrderByKeyAsc("t1", 1L))
                .extracting(CollectionEntity::getKey).containsExactly("authors", "posts");
        assertThat(collections.findByTenantIdAndAppIdAndKey("t1", 1L, "posts")).get()
                .satisfies(c -> assertThat(c.getFieldsJson()).contains("title"));
        assertThatThrownBy(() -> collections.saveAndFlush(collection(1L, "posts")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void memberEmailUniquePerAppAndSearch() {
        members.saveAndFlush(member(1L, "ann@x.com", "Ann"));
        members.saveAndFlush(member(1L, "bob@x.com", "Bob"));
        members.saveAndFlush(member(2L, "ann@x.com", "Ann 2"));

        assertThat(members.existsByTenantIdAndAppIdAndEmail("t1", 1L, "ann@x.com")).isTrue();
        assertThat(members.search("t1", 1L, "%bob%", PageRequest.of(0, 10)).getContent())
                .extracting(SiteMemberEntity::getEmail).containsExactly("bob@x.com");
        assertThat(members.search("t1", 1L, null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThatThrownBy(() -> members.saveAndFlush(member(1L, "ann@x.com", "dup")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static CollectionEntity collection(Long app, String key) {
        CollectionEntity e = new CollectionEntity();
        e.setTenantId("t1");
        e.setAppId(app);
        e.setKey(key);
        e.setName(key);
        e.setFieldsJson("[{\"key\":\"title\",\"type\":\"TEXT\"}]");
        e.setPermissionsJson("{\"read\":\"ANYONE\",\"write\":\"ADMIN\"}");
        return e;
    }

    private static SiteMemberEntity member(Long app, String email, String name) {
        SiteMemberEntity m = new SiteMemberEntity();
        m.setTenantId("t1");
        m.setAppId(app);
        m.setEmail(email);
        m.setPasswordHash("$2a$10$hash");
        m.setDisplayName(name);
        m.setStatus("ACTIVE");
        m.setRolesJson("[\"MEMBER\"]");
        return m;
    }
}
