package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.BlogRequests;
import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.BlogSetupResponse;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.entity.SiteMemberEntity;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.SiteMemberRepository;
import com.mdtl.appforge.runtime.security.MemberTokenService.MemberPrincipal;
import com.mdtl.appforge.runtime.service.impl.BlogServiceImpl;
import com.mdtl.appforge.runtime.service.impl.PublicSiteServiceImpl;
import com.mdtl.appforge.runtime.service.impl.SiteResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Blog: setup idempotency, published/approved filtering, RSS escaping, comment auth, moderation. */
class BlogServiceImplTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final Map<String, CollectionResponse> schemas = new HashMap<>();
    private final Map<String, List<RecordResponse>> data = new HashMap<>();
    private CollectionService collections;
    private RecordService records;
    private SiteMemberService members;
    private SiteMemberRepository memberRepo;
    private PublicSiteServiceImpl publicSite;
    private BlogServiceImpl blog;

    @BeforeEach
    void setUp() {
        collections = mock(CollectionService.class);
        records = mock(RecordService.class);
        members = mock(SiteMemberService.class);
        memberRepo = mock(SiteMemberRepository.class);
        when(collections.find(eq("t1"), eq(5L), anyString()))
                .thenAnswer(inv -> Optional.ofNullable(schemas.get(inv.<String>getArgument(2))));
        when(collections.create(eq("t1"), eq(5L), any())).thenAnswer(inv -> {
            CollectionRequest r = inv.getArgument(2);
            CollectionResponse c = toResponse(r);
            schemas.put(r.key(), c);
            return c;
        });
        when(records.search(eq("t1"), eq(5L), anyString(), any(), any(), any())).thenAnswer(inv -> {
            List<RecordResponse> all = data.getOrDefault(inv.<String>getArgument(2), List.of());
            String field = inv.getArgument(3);
            String value = inv.getArgument(4);
            List<RecordResponse> hits = all.stream()
                    .filter(r -> field == null || String.valueOf(r.data().get(field)).equals(value)).toList();
            return new PageResponse<>(hits, 0, 1000, hits.size(), 1);
        });
        SiteResolver resolver = mock(SiteResolver.class);
        DeploymentEntity d = new DeploymentEntity();
        d.setId(3L);
        d.setApplicationId(5L);
        d.setAppSlug("news");
        d.setSnapshot("{\"site\":{\"siteName\":\"News & <Views>\"},\"pages\":[]}");
        when(resolver.active("t1", "news")).thenReturn(d);
        RuntimeMapper mapper = new RuntimeMapper(json);
        publicSite = new PublicSiteServiceImpl(resolver, collections, records, members, mapper);
        blog = new BlogServiceImpl(collections, records, resolver, members, memberRepo, publicSite, mapper,
                "https://example.org/site/{slug}");
    }

    private static CollectionResponse toResponse(CollectionRequest r) {
        return new CollectionResponse(1L, 5L, r.key(), r.name(),
                r.fields().stream().map(f -> new CollectionResponse.FieldDef(f.key(), f.label(), f.type().name(),
                        Boolean.TRUE.equals(f.required()), Boolean.TRUE.equals(f.unique()))).toList(),
                new CollectionResponse.Permissions(r.permissions().read().name(), r.permissions().write().name()),
                r.slugField(), Instant.now(), Instant.now());
    }

    private static RecordResponse rec(long id, String key, Map<String, Object> d) {
        Instant t = Instant.parse("2026-01-01T00:00:00Z").plusSeconds(id);
        return new RecordResponse(id, 5L, key, d, 0, "a", t, "a", t, List.of());
    }

    private void seed() {
        blog.setup("t1", 5L);
        data.put("posts", new ArrayList<>(List.of(
                rec(1, "posts", Map.of("title", "Hello", "slug", "hello", "status", "published",
                        "publishedAt", "2026-03-01")),
                rec(2, "posts", Map.of("title", "Draft", "slug", "draft", "status", "draft")),
                rec(3, "posts", Map.of("title", "<script>alert('x')</script> & \"q\"\u0001", "slug", "evil",
                        "status", "published", "excerpt", "]]></description><x>", "publishedAt", "2026-04-01")))));
        data.put("comments", new ArrayList<>(List.of(
                rec(10, "comments", Map.of("postSlug", "hello", "authorName", "A", "body", "ok", "approved", true)),
                rec(11, "comments", Map.of("postSlug", "hello", "authorName", "B", "body", "spam", "approved", false)))));
    }

    @Test
    void setupIsIdempotent() {
        BlogSetupResponse first = blog.setup("t1", 5L);
        assertThat(first.created()).containsExactly("posts", "categories", "comments");
        assertThat(first.existing()).isEmpty();
        CollectionResponse comments = first.collections().get(2);
        assertThat(comments.permissions().read()).isEqualTo("ANYONE");
        assertThat(comments.permissions().write()).isEqualTo("MEMBERS");
        assertThat(first.collections().get(0).fields()).extracting(CollectionResponse.FieldDef::key)
                .contains("title", "slug", "coverImage", "body", "category", "tags", "publishedAt", "status");

        BlogSetupResponse second = blog.setup("t1", 5L);
        assertThat(second.created()).isEmpty();
        assertThat(second.existing()).containsExactly("posts", "categories", "comments");
        verify(collections, times(3)).create(eq("t1"), eq(5L), any());
    }

    @Test
    void publicReadsShowOnlyPublishedPostsAndApprovedComments() {
        seed();
        PageResponse<PublicItemResponse> posts = publicSite.items("t1", "news", "posts", null, null, 0, 20, null);
        assertThat(posts.content()).extracting(PublicItemResponse::id).containsExactlyInAnyOrder(1L, 3L);
        assertThat(posts.totalElements()).isEqualTo(2);

        // caller's filter cannot override the visibility rule
        assertThat(publicSite.items("t1", "news", "posts", "status:draft", null, 0, 20, null).content()).isEmpty();
        assertThat(publicSite.items("t1", "news", "posts", "slug:hello", "-publishedAt", 0, 20, null).content())
                .extracting(PublicItemResponse::id).containsExactly(1L);

        assertThat(publicSite.items("t1", "news", "comments", "postSlug:hello", null, 0, 20, null).content())
                .extracting(PublicItemResponse::id).containsExactly(10L);

        assertThat(publicSite.itemBySlug("t1", "news", "posts", "hello", null).id()).isEqualTo(1L);
        assertThatThrownBy(() -> publicSite.itemBySlug("t1", "news", "posts", "draft", null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void publicFormSubmitCannotWriteBlogComments() {
        seed();
        assertThatThrownBy(() -> publicSite.submitForm("t1", "news", "comments",
                new RecordRequest(Map.of("postSlug", "hello", "authorName", "x", "body", "y", "approved", true), null),
                "Bearer m"))
                .isInstanceOf(PublicAccessException.class);
        verify(records, never()).create(any(), any(), any(), any(), any());
    }

    @Test
    void rssEscapesAndOnlyListsPublishedPosts() throws Exception {
        seed();
        String xml = blog.rss("t1", "news");
        assertThat(xml).doesNotContain("<script>").doesNotContain("<x>").doesNotContain("Draft")
                .contains("&lt;script&gt;alert(&apos;x&apos;)&lt;/script&gt; &amp; &quot;q&quot;")
                .contains("<title>News &amp; &lt;Views&gt;</title>")
                .contains("<link>https://example.org/site/news/blog/hello</link>")
                .doesNotContain("\u0001");
        // newest publishedAt first
        assertThat(xml.indexOf("/blog/evil")).isLessThan(xml.indexOf("/blog/hello"));
        // well-formed XML
        var doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        assertThat(doc.getElementsByTagName("item").getLength()).isEqualTo(2);
        assertThat(doc.getElementsByTagName("title").item(1).getTextContent())
                .isEqualTo("<script>alert('x')</script> & \"q\"");
    }

    @Test
    void commentRequiresMemberAndIsStoredUnapprovedWithMemberName() {
        seed();
        when(members.requireActiveMember("t1", 5L, null))
                .thenThrow(PublicAccessException.unauthorized("Member token required"));
        assertThatThrownBy(() -> blog.addComment("t1", "news", "hello",
                new BlogRequests.CommentCreate("hi"), null)).isInstanceOf(PublicAccessException.class);

        when(members.requireActiveMember("t1", 5L, "Bearer m"))
                .thenReturn(new MemberPrincipal(7L, 5L, "t1", List.of()));
        SiteMemberEntity m = new SiteMemberEntity();
        m.setDisplayName("Asha");
        when(memberRepo.findByIdAndTenantIdAndAppId(7L, "t1", 5L)).thenReturn(Optional.of(m));
        when(records.create(eq("t1"), eq(5L), eq("comments"), any(), eq(RuleTrigger.ON_SUBMIT)))
                .thenAnswer(inv -> rec(20, "comments", inv.<RecordRequest>getArgument(3).data()));

        PublicItemResponse c = blog.addComment("t1", "news", "hello", new BlogRequests.CommentCreate(" Nice "),
                "Bearer m");
        assertThat(c.data()).containsEntry("authorName", "Asha").containsEntry("approved", false)
                .containsEntry("body", "Nice").containsEntry("postSlug", "hello");

        // drafts and unknown posts cannot be commented on
        assertThatThrownBy(() -> blog.addComment("t1", "news", "draft", new BlogRequests.CommentCreate("x"),
                "Bearer m")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void moderationListsApprovesAndDeletes() {
        seed();
        PageResponse<RecordResponse> pending = blog.comments("t1", 5L, false, null, 0, 20);
        assertThat(pending.content()).extracting(RecordResponse::id).containsExactly(11L);
        assertThat(blog.comments("t1", 5L, null, "hello", 0, 20).totalElements()).isEqualTo(2);

        when(records.get("t1", 5L, "comments", 11L)).thenReturn(data.get("comments").get(1));
        when(records.update(eq("t1"), eq(5L), eq("comments"), eq(11L), any()))
                .thenAnswer(inv -> rec(11, "comments", inv.<RecordRequest>getArgument(4).data()));
        RecordResponse approved = blog.moderate("t1", 5L, 11L, true);
        assertThat(approved.data()).containsEntry("approved", true).containsEntry("body", "spam");
        ArgumentCaptor<RecordRequest> cap = ArgumentCaptor.forClass(RecordRequest.class);
        verify(records).update(eq("t1"), eq(5L), eq("comments"), eq(11L), cap.capture());
        assertThat(cap.getValue().data()).containsEntry("authorName", "B");

        blog.deleteComment("t1", 5L, 11L);
        verify(records).delete("t1", 5L, "comments", 11L);
    }

    @Test
    void moderationWithoutBlogIs404() {
        assertThatThrownBy(() -> blog.comments("t1", 5L, false, null, 0, 20))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
