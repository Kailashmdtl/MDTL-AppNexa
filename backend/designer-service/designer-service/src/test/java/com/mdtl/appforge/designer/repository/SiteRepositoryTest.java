package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.PageEntity;
import com.mdtl.appforge.designer.entity.SiteEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** V3 migration on H2 (MSSQL mode): designer_sites and the new page columns. */
@SpringBootTest
@Transactional
class SiteRepositoryTest {

    @Autowired
    private SiteRepository sites;
    @Autowired
    private PageRepository pages;

    @Test
    void oneSitePerApplicationAndTenant() {
        SiteEntity s = sites.saveAndFlush(site("t1", 1L));
        sites.saveAndFlush(site("t2", 1L));

        assertThat(sites.findByTenantIdAndApplicationId("t1", 1L)).get()
                .satisfies(x -> {
                    assertThat(x.getId()).isEqualTo(s.getId());
                    assertThat(x.getThemeJson()).contains("primary");
                    assertThat(x.getCreatedAt()).isNotNull();
                });
        assertThat(sites.findByTenantIdAndApplicationId("t1", 2L)).isEmpty();
        assertThatThrownBy(() -> sites.saveAndFlush(site("t1", 1L)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void pageSeoAndDynamicColumnsPersist() {
        PageEntity p = new PageEntity();
        p.setTenantId("t1");
        p.setApplicationId(1L);
        p.setName("Post");
        p.setSlug("post");
        p.setRoutePath("/post");
        p.setLayoutJson("{}");
        p.setSeoJson("{\"title\":\"T\"}");
        p.setPageType("DYNAMIC_ITEM");
        p.setCollectionKey("posts");
        p.setUrlPattern("/blog/{slug}");
        Long id = pages.saveAndFlush(p).getId();

        PageEntity loaded = pages.findById(id).orElseThrow();
        assertThat(loaded.getSeoJson()).contains("\"T\"");
        assertThat(loaded.getPageType()).isEqualTo("DYNAMIC_ITEM");
        assertThat(loaded.getCollectionKey()).isEqualTo("posts");
        assertThat(loaded.getUrlPattern()).isEqualTo("/blog/{slug}");
    }

    private static SiteEntity site(String tenant, Long app) {
        SiteEntity e = new SiteEntity();
        e.setTenantId(tenant);
        e.setApplicationId(app);
        e.setSiteName("Site");
        e.setThemeJson("{\"colors\":{\"primary\":\"#000\"}}");
        e.setMenusJson("[]");
        e.setCustomDomain("www.example.com");
        return e;
    }
}
