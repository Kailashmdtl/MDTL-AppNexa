package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.FormEntity;
import com.mdtl.appforge.designer.entity.PageEntity;
import com.mdtl.appforge.designer.entity.PageVersionEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs the real Flyway migrations on H2 (MSSQL mode) and exercises the repository queries. */
@SpringBootTest
@Transactional
class DesignerRepositoryTest {

    @Autowired
    private PageRepository pages;
    @Autowired
    private PageVersionRepository versions;
    @Autowired
    private FormRepository forms;

    @Test
    void pagesAreOrderedAndSlugIsUniquePerApplication() {
        PageEntity b = pages.save(page("t1", 1L, "b", 2, false));
        pages.save(page("t1", 1L, "a", 1, false));
        pages.save(page("t1", 2L, "a", 0, false));

        assertThat(pages.findByTenantIdAndApplicationIdOrderBySortOrderAscIdAsc("t1", 1L))
                .extracting(PageEntity::getSlug).containsExactly("a", "b");
        assertThat(pages.existsByTenantIdAndApplicationIdAndSlug("t1", 1L, "a")).isTrue();
        assertThat(pages.existsByTenantIdAndApplicationIdAndSlug("t2", 1L, "a")).isFalse();
        assertThat(pages.existsByTenantIdAndApplicationIdAndSlugAndIdNot("t1", 1L, "b", b.getId())).isFalse();
        assertThat(b.getCreatedAt()).isNotNull();

        assertThatThrownBy(() -> pages.saveAndFlush(page("t1", 1L, "a", 0, false)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void clearHomeKeepsOnlyOneHomePage() {
        PageEntity first = pages.save(page("t1", 1L, "first", 0, true));
        PageEntity second = pages.saveAndFlush(page("t1", 1L, "second", 1, true));

        assertThat(pages.clearHome("t1", 1L, second.getId())).isEqualTo(1);
        assertThat(pages.findById(first.getId()).orElseThrow().isHome()).isFalse();
        assertThat(pages.findById(second.getId()).orElseThrow().isHome()).isTrue();
    }

    @Test
    void versionsAreListedNewestFirstAndDeletedWithPage() {
        PageEntity p = pages.save(page("t1", 1L, "home", 0, false));
        for (int i = 1; i <= 3; i++) {
            PageVersionEntity v = new PageVersionEntity();
            v.setPageId(p.getId());
            v.setVersionNumber(i);
            v.setLayoutJson("{\"type\":\"container\",\"v\":" + i + "}");
            versions.save(v);
        }
        assertThat(versions.findByPageIdOrderByVersionNumberDesc(p.getId(), PageRequest.of(0, 2)).getContent())
                .extracting(PageVersionEntity::getVersionNumber).containsExactly(3, 2);
        assertThat(versions.findByPageIdAndVersionNumber(p.getId(), 2).orElseThrow().getLayoutJson())
                .contains("\"v\":2");
        assertThat(versions.deleteByPageId(p.getId())).isEqualTo(3);
    }

    @Test
    void formSearchFiltersByApplicationAndName() {
        forms.save(form("t1", 1L, "Leave Request"));
        forms.save(form("t1", 2L, "Leave Approval"));
        forms.save(form("t2", 1L, "Leave Other"));

        assertThat(forms.search("t1", null, "leave", PageRequest.of(0, 10)).getTotalElements()).isEqualTo(2);
        assertThat(forms.search("t1", 2L, null, PageRequest.of(0, 10)).getContent())
                .extracting(FormEntity::getName).containsExactly("Leave Approval");
    }

    private static PageEntity page(String tenant, Long app, String slug, int order, boolean home) {
        PageEntity e = new PageEntity();
        e.setTenantId(tenant);
        e.setApplicationId(app);
        e.setName(slug);
        e.setSlug(slug);
        e.setRoutePath("/" + slug);
        e.setSortOrder(order);
        e.setHome(home);
        e.setLayoutJson("{\"id\":\"root\",\"type\":\"container\"}");
        return e;
    }

    private static FormEntity form(String tenant, Long app, String name) {
        FormEntity e = new FormEntity();
        e.setTenantId(tenant);
        e.setApplicationId(app);
        e.setName(name);
        e.setSchemaJson("{\"components\":[]}");
        return e;
    }
}
