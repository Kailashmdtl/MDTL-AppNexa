package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.client.WorkflowClient;
import com.mdtl.appforge.runtime.constants.CmsEnums.FieldType;
import com.mdtl.appforge.runtime.constants.CmsEnums.ReadPermission;
import com.mdtl.appforge.runtime.constants.CmsEnums.WritePermission;
import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.entity.CollectionEntity;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.entity.RecordEntity;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.exception.RecordValidationException;
import com.mdtl.appforge.runtime.mapper.CmsMapper;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.CollectionRepository;
import com.mdtl.appforge.runtime.repository.RecordRepository;
import com.mdtl.appforge.runtime.security.CurrentUser;
import com.mdtl.appforge.runtime.service.impl.CollectionServiceImpl;
import com.mdtl.appforge.runtime.service.impl.PublicSiteServiceImpl;
import com.mdtl.appforge.runtime.service.impl.RecordServiceImpl;
import com.mdtl.appforge.runtime.service.impl.SiteResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CmsServicesTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final CmsMapper cmsMapper = new CmsMapper(json);
    private CollectionRepository collections;
    private RecordRepository records;
    private CollectionServiceImpl collectionService;
    private RecordServiceImpl recordService;
    private SiteMemberService members;
    private PublicSiteServiceImpl publicService;

    @BeforeEach
    void setUp() {
        collections = mock(CollectionRepository.class);
        records = mock(RecordRepository.class);
        CurrentUser cu = mock(CurrentUser.class);
        when(cu.id()).thenReturn("system");
        when(collections.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(records.save(any())).thenAnswer(inv -> {
            RecordEntity r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });
        when(records.search(any(), any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));
        collectionService = new CollectionServiceImpl(collections, cmsMapper, cu);
        recordService = new RecordServiceImpl(records, mock(WorkflowClient.class), new RuntimeMapper(json), cu, false,
                collectionService);
        SiteResolver resolver = mock(SiteResolver.class);
        DeploymentEntity d = new DeploymentEntity();
        d.setId(3L);
        d.setApplicationId(5L);
        d.setAppSlug("shop");
        d.setSnapshot("""
                {"pages":[{"slug":"vip","settings":{"memberOnly":true},"layout":{"id":"r","type":"container"}},
                          {"slug":"home","layout":{"id":"r","type":"container","children":[
                             {"id":"m","type":"memberContainer","children":[{"id":"t","type":"text"}]}]}}],
                 "site":{"siteName":"Shop"},"collections":[],"forms":[]}""");
        when(resolver.active("t1", "shop")).thenReturn(d);
        members = mock(SiteMemberService.class);
        publicService = new PublicSiteServiceImpl(resolver, collectionService, recordService, members,
                new RuntimeMapper(json));
    }

    private void schema(ReadPermission read, WritePermission write) {
        CollectionRequest r = new CollectionRequest("posts", "Posts", List.of(
                new CollectionRequest.Field("title", "Title", FieldType.TEXT, true, false),
                new CollectionRequest.Field("slug", null, FieldType.TEXT, false, true),
                new CollectionRequest.Field("views", null, FieldType.NUMBER, false, false),
                new CollectionRequest.Field("published", null, FieldType.DATE, false, false),
                new CollectionRequest.Field("tags", null, FieldType.TAGS, false, false),
                new CollectionRequest.Field("link", null, FieldType.URL, false, false)),
                new CollectionRequest.Permissions(read, write), "slug");
        CollectionEntity e = new CollectionEntity();
        e.setId(1L);
        e.setAppId(5L);
        e.setKey("posts");
        e.setName("Posts");
        e.setFieldsJson(cmsMapper.toJson(cmsMapper.toFieldDefs(r.fields())));
        e.setPermissionsJson(cmsMapper.toJson(cmsMapper.toPermissions(r.permissions())));
        e.setSlugField("slug");
        when(collections.findByTenantIdAndAppIdAndKey("t1", 5L, "posts")).thenReturn(Optional.of(e));
    }

    @Test
    void createCollectionDefaultsPermissionsAndValidatesSchema() {
        CollectionResponse c = collectionService.create("t1", 5L, new CollectionRequest("posts", "Posts",
                List.of(new CollectionRequest.Field("title", null, FieldType.TEXT, true, null)), null, "title"));
        assertThat(c.permissions().read()).isEqualTo("ANYONE");
        assertThat(c.permissions().write()).isEqualTo("ADMIN");
        assertThat(c.fields().get(0).label()).isEqualTo("title");

        assertThatThrownBy(() -> collectionService.create("t1", 5L, new CollectionRequest("p2", "P", List.of(
                new CollectionRequest.Field("a", null, FieldType.TEXT, null, null),
                new CollectionRequest.Field("a", null, FieldType.NUMBER, null, null)), null, "x")))
                .isInstanceOf(RecordValidationException.class)
                .satisfies(e -> assertThat(((RecordValidationException) e).getErrors())
                        .containsKeys("fields[1].key", "slugField"));
    }

    @Test
    void recordsAreValidatedAgainstFieldTypes() {
        schema(ReadPermission.ANYONE, WritePermission.ADMIN);
        assertThatThrownBy(() -> recordService.create("t1", 5L, "posts", new RecordRequest(Map.of(
                "views", "many", "published", "yesterday", "tags", List.of(1), "link", "javascript:x"), null),
                RuleTrigger.ON_CREATE))
                .isInstanceOf(RecordValidationException.class)
                .satisfies(e -> assertThat(((RecordValidationException) e).getErrors())
                        .containsKeys("title", "views", "published", "tags", "link"));

        RecordResponse ok = recordService.create("t1", 5L, "posts", new RecordRequest(Map.of("title", "Hi",
                "views", 3, "published", "2026-01-02", "tags", List.of("a"), "link", "https://x.y"), null), null);
        assertThat(ok.id()).isEqualTo(1L);
    }

    @Test
    void uniqueFieldIsEnforced() {
        schema(ReadPermission.ANYONE, WritePermission.ADMIN);
        RecordEntity other = new RecordEntity();
        other.setId(2L);
        other.setData("{\"title\":\"A\",\"slug\":\"hello\"}");
        when(records.search(eq("t1"), eq(5L), eq("posts"), any(), any(), any())).thenReturn(new PageImpl<>(List.of(other)));

        assertThatThrownBy(() -> recordService.create("t1", 5L, "posts",
                new RecordRequest(Map.of("title", "B", "slug", "hello"), null), null))
                .satisfies(e -> assertThat(((RecordValidationException) e).getErrors()).containsEntry("slug", "must be unique"));
    }

    @Test
    void publicReadHonoursPermissions() {
        schema(ReadPermission.ADMIN, WritePermission.ADMIN);
        assertThatThrownBy(() -> publicService.items("t1", "shop", "posts", null, null, 0, 10, null))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        schema(ReadPermission.MEMBERS, WritePermission.ADMIN);
        when(members.requireActiveMember("t1", 5L, null)).thenThrow(PublicAccessException.unauthorized("login"));
        assertThatThrownBy(() -> publicService.items("t1", "shop", "posts", null, null, 0, 10, null))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        assertThat(publicService.items("t1", "shop", "posts", null, null, 0, 10, "Bearer ok").content()).isEmpty();
        verify(members).requireActiveMember("t1", 5L, "Bearer ok");

        assertThatThrownBy(() -> publicService.items("t1", "shop", "nothing", null, null, 0, 10, null))
                .isInstanceOf(com.mdtl.appforge.runtime.exception.ResourceNotFoundException.class);
    }

    @Test
    void publicItemsFilterSortAndBySlug() {
        schema(ReadPermission.ANYONE, WritePermission.ADMIN);
        RecordEntity a = rec(1L, "{\"title\":\"A\",\"slug\":\"a\",\"views\":5}");
        RecordEntity b = rec(2L, "{\"title\":\"B\",\"slug\":\"b\",\"views\":50}");
        when(records.search(eq("t1"), eq(5L), eq("posts"), any(), any(), any())).thenReturn(new PageImpl<>(List.of(a, b)));

        PageResponse<?> sorted = publicService.items("t1", "shop", "posts", "title:A", "-views", 0, 10, null);
        assertThat(sorted.content()).extracting("id").containsExactly(2L, 1L);
        verify(records, atLeastOnce()).search(eq("t1"), eq(5L), eq("posts"), contains("\"title\":\"A\""), any(), any());

        assertThat(publicService.itemBySlug("t1", "shop", "posts", "b", null).id()).isEqualTo(2L);
        assertThatThrownBy(() -> publicService.itemBySlug("t1", "shop", "posts", "zzz", null))
                .isInstanceOf(com.mdtl.appforge.runtime.exception.ResourceNotFoundException.class);
    }

    @Test
    void formSubmitHonoursWritePermission() {
        schema(ReadPermission.ANYONE, WritePermission.ADMIN);
        assertThatThrownBy(() -> publicService.submitForm("t1", "shop", "posts",
                new RecordRequest(Map.of("title", "x"), null), null))
                .satisfies(e -> assertThat(((PublicAccessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        RecordResponse r = publicService.submitForm("t1", "shop", "contact",
                new RecordRequest(Map.of("email", "a@b.c"), null), null);
        assertThat(r.collectionKey()).isEqualTo("contact");
    }

    @Test
    void siteStripsMemberOnlyContentForAnonymousVisitors() {
        var anon = publicService.site("t1", "shop", null);
        assertThat(anon.site().path("siteName").asString()).isEqualTo("Shop");
        assertThat(anon.snapshot().path("pages").get(0).path("locked").asBoolean()).isTrue();
        assertThat(anon.snapshot().path("pages").get(0).get("layout").isNull()).isTrue();
        assertThat(anon.snapshot().path("pages").get(1).path("layout").path("children").get(0).path("children"))
                .isEmpty();

        var member = publicService.site("t1", "shop", "Bearer ok");
        assertThat(member.snapshot().path("pages").get(0).path("layout").path("type").asString()).isEqualTo("container");
        assertThat(member.snapshot().path("pages").get(1).path("layout").path("children").get(0).path("children"))
                .hasSize(1);
    }

    private static RecordEntity rec(Long id, String data) {
        RecordEntity r = new RecordEntity();
        r.setId(id);
        r.setApplicationId(5L);
        r.setCollectionKey("posts");
        r.setData(data);
        r.setCreatedAt(Instant.now());
        return r;
    }
}
