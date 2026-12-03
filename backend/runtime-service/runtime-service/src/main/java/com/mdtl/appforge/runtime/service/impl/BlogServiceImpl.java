package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.constants.BlogConstants;
import com.mdtl.appforge.runtime.constants.CmsEnums.FieldType;
import com.mdtl.appforge.runtime.constants.CmsEnums.ReadPermission;
import com.mdtl.appforge.runtime.constants.CmsEnums.WritePermission;
import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.BlogRequests;
import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.request.CollectionRequest.Field;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.BlogSetupResponse;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.SiteMemberRepository;
import com.mdtl.appforge.runtime.security.MemberTokenService.MemberPrincipal;
import com.mdtl.appforge.runtime.service.BlogService;
import com.mdtl.appforge.runtime.service.CollectionService;
import com.mdtl.appforge.runtime.service.RecordService;
import com.mdtl.appforge.runtime.service.SiteMemberService;
import com.mdtl.appforge.runtime.validation.KeyValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BlogServiceImpl implements BlogService {

    private static final int MAX_SCAN = PublicSiteServiceImpl.MAX_SORT_SCAN;

    private final CollectionService collectionService;
    private final RecordService recordService;
    private final SiteResolver siteResolver;
    private final SiteMemberService memberService;
    private final SiteMemberRepository memberRepository;
    private final PublicSiteServiceImpl publicSite;
    private final RuntimeMapper mapper;
    private final String baseUrl;

    public BlogServiceImpl(CollectionService collectionService, RecordService recordService, SiteResolver siteResolver,
                           SiteMemberService memberService, SiteMemberRepository memberRepository,
                           PublicSiteServiceImpl publicSite, RuntimeMapper mapper,
                           @Value("${appforge.public-site.base-url:http://localhost:4200/site/{slug}}") String baseUrl) {
        this.collectionService = collectionService;
        this.recordService = recordService;
        this.siteResolver = siteResolver;
        this.memberService = memberService;
        this.memberRepository = memberRepository;
        this.publicSite = publicSite;
        this.mapper = mapper;
        this.baseUrl = baseUrl;
    }

    static List<CollectionRequest> blogCollections() {
        return List.of(
                new CollectionRequest(BlogConstants.POSTS, "Posts", List.of(
                        new Field("title", "Title", FieldType.TEXT, true, false),
                        new Field("slug", "Slug", FieldType.TEXT, true, true),
                        new Field("excerpt", "Excerpt", FieldType.TEXT, false, false),
                        new Field("coverImage", "Cover image", FieldType.IMAGE, false, false),
                        new Field("body", "Body", FieldType.RICH_TEXT, false, false),
                        new Field("category", "Category", FieldType.REFERENCE, false, false),
                        new Field("tags", "Tags", FieldType.TAGS, false, false),
                        new Field("author", "Author", FieldType.TEXT, false, false),
                        new Field("publishedAt", "Published at", FieldType.DATE, false, false),
                        new Field("status", "Status", FieldType.TEXT, false, false)),
                        new CollectionRequest.Permissions(ReadPermission.ANYONE, WritePermission.ADMIN), "slug"),
                new CollectionRequest(BlogConstants.CATEGORIES, "Categories", List.of(
                        new Field("name", "Name", FieldType.TEXT, true, false),
                        new Field("slug", "Slug", FieldType.TEXT, true, true)),
                        new CollectionRequest.Permissions(ReadPermission.ANYONE, WritePermission.ADMIN), "slug"),
                new CollectionRequest(BlogConstants.COMMENTS, "Comments", List.of(
                        new Field("postSlug", "Post slug", FieldType.TEXT, true, false),
                        new Field("authorName", "Author name", FieldType.TEXT, true, false),
                        new Field("body", "Comment", FieldType.TEXT, true, false),
                        new Field("approved", "Approved", FieldType.BOOLEAN, false, false)),
                        new CollectionRequest.Permissions(ReadPermission.ANYONE, WritePermission.MEMBERS), null));
    }

    @Override
    public BlogSetupResponse setup(String tenantId, Long appId) {
        List<String> created = new ArrayList<>();
        List<String> existing = new ArrayList<>();
        List<CollectionResponse> result = new ArrayList<>();
        for (CollectionRequest r : blogCollections()) {
            var found = collectionService.find(tenantId, appId, r.key());
            if (found.isPresent()) {
                existing.add(r.key());
                result.add(found.get());
            } else {
                created.add(r.key());
                result.add(collectionService.create(tenantId, appId, r));
            }
        }
        return new BlogSetupResponse(created, existing, result);
    }

    @Override
    public PageResponse<RecordResponse> comments(String tenantId, Long appId, Boolean approved, String postSlug,
                                                 int page, int size) {
        requireComments(tenantId, appId);
        String field = StringUtils.hasText(postSlug) ? "postSlug" : (approved != null ? "approved" : null);
        String value = StringUtils.hasText(postSlug) ? postSlug : (approved != null ? approved.toString() : null);
        List<RecordResponse> all = recordService.search(tenantId, appId, BlogConstants.COMMENTS, field, value,
                        PageRequest.of(0, MAX_SCAN, Sort.by(Sort.Direction.DESC, "id"))).content().stream()
                .filter(r -> approved == null || approved == Boolean.TRUE.equals(r.data().get("approved")))
                .filter(r -> !StringUtils.hasText(postSlug) || postSlug.equals(r.data().get("postSlug")))
                .toList();
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), PublicSiteServiceImpl.MAX_PAGE_SIZE);
        int from = Math.min(p * s, all.size());
        int to = Math.min(from + s, all.size());
        return new PageResponse<>(all.subList(from, to), p, s, all.size(), (all.size() + s - 1) / s);
    }

    @Override
    public RecordResponse moderate(String tenantId, Long appId, Long commentId, boolean approved) {
        requireComments(tenantId, appId);
        RecordResponse r = recordService.get(tenantId, appId, BlogConstants.COMMENTS, commentId);
        Map<String, Object> data = new LinkedHashMap<>(r.data());
        data.put("approved", approved);
        return recordService.update(tenantId, appId, BlogConstants.COMMENTS, commentId,
                new RecordRequest(data, null));
    }

    @Override
    public void deleteComment(String tenantId, Long appId, Long commentId) {
        recordService.delete(tenantId, appId, BlogConstants.COMMENTS, commentId);
    }

    @Override
    public PublicItemResponse addComment(String tenantId, String slug, String postSlug,
                                         BlogRequests.CommentCreate request, String authorization) {
        DeploymentEntity d = siteResolver.active(tenantId, slug);
        Long appId = d.getApplicationId();
        MemberPrincipal member = memberService.requireActiveMember(tenantId, appId, authorization);
        requireComments(tenantId, appId);
        publishedPost(tenantId, appId, postSlug);
        String authorName = memberRepository.findByIdAndTenantIdAndAppId(member.memberId(), tenantId, appId)
                .map(m -> m.getDisplayName())
                .filter(StringUtils::hasText)
                .orElse("Member");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("postSlug", postSlug);
        data.put("authorName", authorName);
        data.put("body", request.body().trim());
        data.put("approved", false);
        RecordResponse r = recordService.create(tenantId, appId, BlogConstants.COMMENTS,
                new RecordRequest(data, null), RuleTrigger.ON_SUBMIT);
        return new PublicItemResponse(r.id(), r.data(), r.createdAt(), r.updatedAt());
    }

    @Override
    public String rss(String tenantId, String slug) {
        DeploymentEntity d = siteResolver.active(tenantId, slug);
        Long appId = d.getApplicationId();
        publicSite.readableCollection(tenantId, appId, BlogConstants.POSTS, null);
        List<RecordResponse> posts = recordService.search(tenantId, appId, BlogConstants.POSTS, "status",
                        BlogConstants.STATUS_PUBLISHED, PageRequest.of(0, MAX_SCAN, Sort.by(Sort.Direction.DESC, "id")))
                .content().stream()
                .filter(r -> new BlogConstants.Visibility("status").matches(r.data()))
                .sorted(Comparator.comparing(BlogServiceImpl::published, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(BlogConstants.RSS_ITEMS)
                .toList();

        String siteLink = baseUrl.replace("{slug}", UriUtils.encodePathSegment(slug, StandardCharsets.UTF_8));
        String title = siteTitle(d, slug);
        StringBuilder x = new StringBuilder(4096);
        x.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rss version=\"2.0\">\n<channel>\n");
        tag(x, "title", title);
        tag(x, "link", siteLink + "/blog");
        tag(x, "description", title + " blog");
        if (!posts.isEmpty()) {
            tag(x, "lastBuildDate", rfc822(published(posts.get(0))));
        }
        for (RecordResponse p : posts) {
            String link = siteLink + "/blog/"
                    + UriUtils.encodePathSegment(String.valueOf(p.data().get("slug")), StandardCharsets.UTF_8);
            x.append("<item>\n");
            tag(x, "title", str(p.data().get("title")));
            tag(x, "link", link);
            x.append("<guid isPermaLink=\"true\">").append(escape(link)).append("</guid>\n");
            tag(x, "description", str(p.data().get("excerpt")));
            if (StringUtils.hasText(str(p.data().get("author")))) {
                tag(x, "author", str(p.data().get("author")));
            }
            Instant pub = published(p);
            if (pub != null) {
                tag(x, "pubDate", rfc822(pub));
            }
            x.append("</item>\n");
        }
        x.append("</channel>\n</rss>\n");
        return x.toString();
    }

    private String siteTitle(DeploymentEntity d, String slug) {
        try {
            JsonNode snapshot = mapper.readTree(d.getSnapshot());
            String name = snapshot.path("site").path("siteName").asString("");
            if (name.isBlank()) {
                name = snapshot.path("application").path("name").asString("");
            }
            return name.isBlank() ? slug : name;
        } catch (RuntimeException e) {
            return slug;
        }
    }

    private void requireComments(String tenantId, Long appId) {
        CollectionResponse c = collectionService.find(tenantId, appId, BlogConstants.COMMENTS)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", BlogConstants.COMMENTS));
        if (BlogConstants.visibility(c) == null) {
            throw new ResourceNotFoundException("Collection", BlogConstants.COMMENTS);
        }
    }

    private void publishedPost(String tenantId, Long appId, String postSlug) {
        KeyValidator.require(postSlug, "post slug");
        collectionService.find(tenantId, appId, BlogConstants.POSTS)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", BlogConstants.POSTS));
        BlogConstants.Visibility published = new BlogConstants.Visibility("status");
        recordService.search(tenantId, appId, BlogConstants.POSTS, "slug", postSlug,
                        PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"))).content().stream()
                .filter(r -> postSlug.equals(r.data().get("slug")) && published.matches(r.data()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Post", postSlug));
    }

    static Instant published(RecordResponse r) {
        Object v = r.data().get("publishedAt");
        if (v instanceof String s && !s.isBlank()) {
            try {
                return s.length() == 10 ? LocalDate.parse(s).atStartOfDay(ZoneOffset.UTC).toInstant()
                        : OffsetDateTime.parse(s).toInstant();
            } catch (RuntimeException e) {
                try {
                    return Instant.parse(s);
                } catch (RuntimeException ignored) {
                    // fall back to createdAt
                }
            }
        }
        return r.createdAt();
    }

    private static String rfc822(Instant i) {
        return i == null ? "" : DateTimeFormatter.RFC_1123_DATE_TIME.format(i.atOffset(ZoneOffset.UTC));
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static void tag(StringBuilder x, String name, String value) {
        x.append('<').append(name).append('>').append(escape(value)).append("</").append(name).append(">\n");
    }

    /** XML 1.0 escaping; characters not allowed in XML 1.0 are dropped. */
    static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length() + 16);
        s.codePoints().forEach(c -> {
            switch (c) {
                case '&' -> b.append("&amp;");
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '"' -> b.append("&quot;");
                case '\'' -> b.append("&apos;");
                default -> {
                    if (c == 0x9 || c == 0xA || c == 0xD || (c >= 0x20 && c <= 0xD7FF)
                            || (c >= 0xE000 && c <= 0xFFFD) || (c >= 0x10000 && c <= 0x10FFFF)) {
                        b.appendCodePoint(c);
                    }
                }
            }
        });
        return b.toString();
    }
}
