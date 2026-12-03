package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.CustomComponentEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the V2 migration on H2 (MSSQL mode) and exercises the custom component queries. */
@SpringBootTest
@Transactional
class CustomComponentRepositoryTest {

    @Autowired
    private CustomComponentRepository repository;

    @Test
    void searchIsTenantScopedAndMatchesNameOrType() {
        CustomComponentEntity saved = repository.saveAndFlush(component("t1", "Page Header", "section"));
        repository.saveAndFlush(component("t1", "Price card", "card"));
        repository.saveAndFlush(component("t2", "Header", "section"));

        assertThat(repository.search("t1", null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(repository.search("t1", "HEADER", PageRequest.of(0, 10)).getContent())
                .extracting(CustomComponentEntity::getName).containsExactly("Page Header");
        assertThat(repository.search("t1", "card", PageRequest.of(0, 10)).getContent())
                .extracting(CustomComponentEntity::getName).containsExactly("Price card");
        assertThat(repository.findByIdAndTenantId(saved.getId(), "t2")).isEmpty();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void largeDefinitionIsStored() {
        CustomComponentEntity e = component("t1", "Big", "widget");
        e.setDefinition("{\"text\":\"" + "x".repeat(6000) + "\"}");
        CustomComponentEntity saved = repository.saveAndFlush(e);
        assertThat(repository.findById(saved.getId()).orElseThrow().getDefinition()).hasSizeGreaterThan(6000);
    }

    private static CustomComponentEntity component(String tenant, String name, String type) {
        CustomComponentEntity e = new CustomComponentEntity();
        e.setTenantId(tenant);
        e.setName(name);
        e.setType(type);
        e.setDefinition("{}");
        return e;
    }
}
