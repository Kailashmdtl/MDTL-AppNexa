package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.client.ApplicationServiceClient;
import com.mdtl.appforge.designer.constants.SectionTemplates;
import com.mdtl.appforge.designer.constants.ThemePresets;
import com.mdtl.appforge.designer.constants.WidgetCatalog;
import com.mdtl.appforge.designer.dto.request.CreatePageRequest;
import com.mdtl.appforge.designer.dto.request.SiteRequest;
import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.dto.response.SiteResponse;
import com.mdtl.appforge.designer.entity.PageEntity;
import com.mdtl.appforge.designer.entity.SiteEntity;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.PageRepository;
import com.mdtl.appforge.designer.repository.PageVersionRepository;
import com.mdtl.appforge.designer.repository.SiteRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.impl.ApplicationGuard;
import com.mdtl.appforge.designer.service.impl.PageHtmlExporter;
import com.mdtl.appforge.designer.service.impl.PageServiceImpl;
import com.mdtl.appforge.designer.service.impl.SiteServiceImpl;
import com.mdtl.appforge.designer.validation.LayoutValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SiteServiceImplTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final DesignerMapper mapper = new DesignerMapper(json);
    private SiteRepository repository;
    private SiteServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(SiteRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> {
            SiteEntity e = inv.getArgument(0);
            if (e.getId() == null) {
                e.setId(3L);
            }
            return e;
        });
        service = new SiteServiceImpl(repository, mapper, new LayoutValidator(), currentUser,
                new ApplicationGuard(mock(ApplicationServiceClient.class), false));
    }

    @Test
    void getCreatesSiteWithDefaults() {
        when(repository.findByTenantIdAndApplicationId("t1", 5L)).thenReturn(Optional.empty());

        SiteResponse r = service.getOrCreate("t1", 5L);

        assertThat(r.id()).isEqualTo(3L);
        assertThat(r.siteName()).isEqualTo("My site");
        assertThat(r.theme().path("colors").path("primary").asString()).startsWith("#");
        assertThat(r.header().path("type").asString()).isEqualTo("container");
        assertThat(r.menus().get(0).path("id").asString()).isEqualTo("main");
        assertThat(r.seoDefaults().path("robotsIndex").asBoolean()).isTrue();
        verify(repository).save(any());
    }

    @Test
    void getReturnsExistingWithoutSaving() {
        SiteEntity e = new SiteEntity();
        e.setId(9L);
        e.setSiteName("Shop");
        when(repository.findByTenantIdAndApplicationId("t1", 5L)).thenReturn(Optional.of(e));

        assertThat(service.getOrCreate("t1", 5L).siteName()).isEqualTo("Shop");
        verify(repository, never()).save(any());
    }

    @Test
    void updateKeepsNullFieldsAndClearsBlankOnes() {
        SiteEntity e = new SiteEntity();
        e.setId(9L);
        e.setSiteName("Shop");
        e.setLogoUrl("https://x/logo.png");
        e.setThemeJson("{\"radius\":\"4px\"}");
        when(repository.findByTenantIdAndApplicationId("t1", 5L)).thenReturn(Optional.of(e));

        SiteResponse r = service.update("t1", 5L, new SiteRequest("New", null, null, null,
                json.readTree("[{\"id\":\"main\",\"label\":\"Main\",\"items\":[{\"label\":\"Home\",\"pageSlug\":\"home\"}]}]"),
                null, "", null, "WWW.Example.com"));

        assertThat(r.siteName()).isEqualTo("New");
        assertThat(r.logoUrl()).isNull();
        assertThat(r.theme().path("radius").asString()).isEqualTo("4px");
        assertThat(r.menus().get(0).path("items").get(0).path("pageSlug").asString()).isEqualTo("home");
        assertThat(r.customDomain()).isEqualTo("www.example.com");
        assertThat(e.getUpdatedBy()).isEqualTo("u1");
    }

    @Test
    void updateRejectsInvalidStructures() {
        assertThatThrownBy(() -> service.update("t1", 5L, new SiteRequest(null, json.readTree("[1]"),
                json.readTree("{\"children\":[]}"), null, json.readTree("{}"), "javascript:alert(1)", null,
                null, null)))
                .isInstanceOf(InvalidDesignException.class)
                .satisfies(ex -> assertThat(((InvalidDesignException) ex).getFieldErrors())
                        .containsKeys("theme", "header.type", "menus", "faviconUrl"));
        verify(repository, never()).save(any());
    }

    @Test
    void presetsAndSectionsUseCatalogWidgetsAndValidLayouts() {
        assertThat(ThemePresets.PRESETS).hasSizeGreaterThanOrEqualTo(6);
        assertThat(SectionTemplates.SECTIONS).extracting(s -> s.key())
                .contains("hero", "features", "testimonials", "pricing", "gallery", "contact", "team", "faq",
                        "cta", "footer");
        LayoutValidator validator = new LayoutValidator();
        SectionTemplates.SECTIONS.forEach(s -> {
            JsonNode tree = mapper.toTree(s.layout());
            validator.validate(tree);
            assertThat(types(tree, new HashSet<>())).isSubsetOf(WidgetCatalog.TYPES);
        });
        assertThat(types(mapper.toTree(SectionTemplates.headerTree()), new HashSet<>()))
                .isSubsetOf(WidgetCatalog.TYPES);
        assertThat(WidgetCatalog.TYPES).contains("navbar", "hero", "gallery", "video", "map", "socialLinks",
                "spacer", "icon", "richText", "collectionRepeater", "loginButton", "memberContainer");
    }

    @Test
    void dynamicPageNeedsCollectionAndStoresSeo() {
        PageRepository pages = mock(PageRepository.class);
        when(pages.save(any())).thenAnswer(inv -> {
            PageEntity p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });
        CurrentUser cu = mock(CurrentUser.class);
        PageServiceImpl pageService = new PageServiceImpl(pages, mock(PageVersionRepository.class), mapper,
                new LayoutValidator(), new PageHtmlExporter(), cu,
                new ApplicationGuard(mock(ApplicationServiceClient.class), false));

        assertThatThrownBy(() -> pageService.create("t1", new CreatePageRequest(5L, "Post", null, null, null,
                null, null, null, null, null, "DYNAMIC_ITEM", null, "/blog/{slug}")))
                .isInstanceOf(InvalidDesignException.class);

        DesignPageResponse r = pageService.create("t1", new CreatePageRequest(5L, "Post", null, null, null,
                null, null, null, null, json.readTree("{\"title\":\"Blog\",\"noIndex\":false}"), "DYNAMIC_ITEM",
                "posts", "/blog/{slug}"));
        assertThat(r.pageType()).isEqualTo("DYNAMIC_ITEM");
        assertThat(r.collectionKey()).isEqualTo("posts");
        assertThat(r.urlPattern()).isEqualTo("/blog/{slug}");
        assertThat(r.seo().path("title").asString()).isEqualTo("Blog");

        DesignPageResponse plain = pageService.create("t1", new CreatePageRequest(5L, "About", null, null, null,
                null, null, null, null, null, null, null, null));
        assertThat(plain.pageType()).isEqualTo("STATIC");
    }

    private static Set<String> types(JsonNode node, Set<String> out) {
        out.add(node.path("type").asString());
        node.path("children").forEach(c -> types(c, out));
        return out;
    }
}
