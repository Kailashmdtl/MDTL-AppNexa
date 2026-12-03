package com.mdtl.appforge.template.repository;

import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.entity.EntityModelEntity;
import com.mdtl.appforge.template.entity.TemplateEntity;
import com.mdtl.appforge.template.mapper.JsonSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real Flyway migrations (incl. seeded built-ins) on H2 (MSSQL mode). */
@SpringBootTest
@Transactional
class RepositoryTest {

    @Autowired
    private TemplateRepository templates;

    @Autowired
    private EntityModelRepository models;

    @Test
    void builtInTemplatesAreSeededValidJsonAndVisibleToEveryTenant() {
        var all = templates.search("any-tenant", null, true, null, PageRequest.of(0, 50)).getContent();
        assertThat(all).extracting(TemplateEntity::getName)
                .contains("CRUD List Page", "Login Page", "Leave Request Form", "Dashboard Page");
        all.forEach(t -> assertThat(JsonSupport.tryReadTree(t.getContent())).isNotNull());
        assertThat(templates.search("x", TemplateCategory.FORM, null, "LEAVE", PageRequest.of(0, 10))
                .getContent()).hasSize(1);
    }

    @Test
    void tenantTemplatesAreIsolated() {
        TemplateEntity t = new TemplateEntity();
        t.setTenantId("t1");
        t.setCategory(TemplateCategory.APP);
        t.setName("Mine");
        t.setContent("{}");
        t = templates.save(t);
        assertThat(templates.findVisible(t.getId(), "t1")).isPresent();
        assertThat(templates.findVisible(t.getId(), "t2")).isEmpty();
        assertThat(templates.existsByTenantIdAndName("t1", "Mine")).isTrue();
    }

    @Test
    void entityModelsArePerApplication() {
        EntityModelEntity e = new EntityModelEntity();
        e.setTenantId("t1");
        e.setApplicationId(7L);
        e.setName("Employee");
        e.setTableName("employee");
        e.setFieldsJson("[{\"name\":\"name\",\"type\":\"STRING\"}]");
        models.save(e);
        assertThat(models.findByTenantIdAndApplicationIdOrderByNameAsc("t1", 7L)).hasSize(1);
        assertThat(models.findByTenantIdAndApplicationIdOrderByNameAsc("t1", 8L)).isEmpty();
        assertThat(models.existsByTenantIdAndApplicationIdAndNameIgnoreCase("t1", 7L, "EMPLOYEE")).isTrue();
        assertThat(models.existsByTenantIdAndApplicationIdAndTableNameIgnoreCase("t1", 7L, "employee")).isTrue();
    }
}
