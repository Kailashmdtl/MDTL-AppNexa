package com.mdtl.appforge.runtime.service.impl;

import com.mdtl.appforge.runtime.constants.BlogConstants;
import com.mdtl.appforge.runtime.constants.CmsEnums.ReadPermission;
import com.mdtl.appforge.runtime.constants.CmsEnums.WritePermission;
import com.mdtl.appforge.runtime.constants.RuleTrigger;
import com.mdtl.appforge.runtime.dto.request.RecordRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.dto.response.PageResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.dto.response.PublicSiteResponse;
import com.mdtl.appforge.runtime.dto.response.RecordResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.exception.BusinessRuleException;
import com.mdtl.appforge.runtime.exception.PublicAccessException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.service.CollectionService;
import com.mdtl.appforge.runtime.service.PublicSiteService;
import com.mdtl.appforge.runtime.service.RecordService;
import com.mdtl.appforge.runtime.service.SiteMemberService;
import com.mdtl.appforge.runtime.validation.KeyValidator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class PublicSiteServiceImpl implements PublicSiteService {

    static final int MAX_PAGE_SIZE = 100;
    /** Records loaded for sorting by a data field (sorted in memory). */
    static final int MAX_SORT_SCAN = 1000;
    private static final Set<String> DB_SORTABLE = Set.of("id", "createdAt", "updatedAt");

    private final SiteResolver siteResolver;
    private final CollectionService collectionService;
    private final RecordService recordService;
    private final SiteMemberService memberService;
    private final RuntimeMapper mapper;

    public PublicSiteServiceImpl(SiteResolver siteResolver, CollectionService collectionService,
                                 RecordService recordService, SiteMemberService memberService,
                                 RuntimeMapper mapper) {
        this.siteResolver = siteResolver;
        this.collectionService = collectionService;
        this.recordService = recordService;
        this.memberService = memberService;
        this.mapper = mapper;
    }

    @Override
    public PublicSiteResponse site(String tenantId, String slug, String authorization) {
        DeploymentEntity d = siteResolver.active(tenantId, slug);
        JsonNode snapshot = mapper.readTree(d.getSnapshot());
        if (!isMember(tenantId, d.getApplicationId(), authorization)) {
            stripMemberContent(snapshot);
        }
        JsonNode site = snapshot.get("site");
        return new PublicSiteResponse(d.getApplicationId(), d.getAppSlug(), d.getId(), d.getVersion(),
                d.getDeployedAt(), site, snapshot);
    }

    @Override
    public PageResponse<PublicItemResponse> items(String tenantId, String slug, String key, String filter,
                                                  String sort, int page, int size, String authorization) {
        DeploymentEntity d = siteResolver.active(tenantId, slug);
        CollectionResponse c = readableCollection(tenantId, d.getApplicationId(), key, authorization);
        BlogConstants.Visibility vis = BlogConstants.visibility(c);
        String field = null;
        String value = null;
        if (StringUtils.hasText(filter)) {
            int colon = filter.indexOf(':');
            if (colon <= 0) {
                throw new BusinessRuleException("filter must be field:value");
            }
            field = KeyValidator.require(filter.substring(0, colon), "filter field");
            value = filter.substring(colon + 1);
        }
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        SortSpec spec = SortSpec.parse(sort);

        if (vis == null && DB_SORTABLE.contains(spec.field())) {
            Sort.Direction dir = spec.desc() ? Sort.Direction.DESC : Sort.Direction.ASC;
            PageResponse<RecordResponse> r = recordService.search(tenantId, d.getApplicationId(), key, field, value,
                    PageRequest.of(p, s, Sort.by(dir, spec.field()).and(Sort.by(Sort.Direction.DESC, "id"))));
            return new PageResponse<>(r.content().stream().map(PublicSiteServiceImpl::toItem).toList(), r.page(),
                    r.size(), r.totalElements(), r.totalPages());
        }
        KeyValidator.require(spec.field(), "sort field");
        // Blog collections: the visibility rule is the DB filter, the caller's filter is applied exactly in memory.
        String dbField = vis != null ? vis.field() : field;
        String dbValue = vis != null ? ("approved".equals(vis.field()) ? "true" : BlogConstants.STATUS_PUBLISHED)
                : value;
        PageResponse<RecordResponse> all = recordService.search(tenantId, d.getApplicationId(), key, dbField, dbValue,
                PageRequest.of(0, MAX_SORT_SCAN, Sort.by(Sort.Direction.DESC, "id")));
        String f = field;
        String v = value;
        List<RecordResponse> sorted = new ArrayList<>(all.content().stream()
                .filter(r -> vis == null || vis.matches(r.data()))
                .filter(r -> vis == null || f == null || fieldMatches(r.data().get(f), v))
                .toList());
        Comparator<Object> values = spec.desc() ? (a, b) -> compareValues(b, a) : PublicSiteServiceImpl::compareValues;
        sorted.sort(Comparator.comparing((RecordResponse r) -> sortValue(r, spec.field()),
                Comparator.nullsLast(values)));
        int from = Math.min(p * s, sorted.size());
        int to = Math.min(from + s, sorted.size());
        long total = sorted.size();
        return new PageResponse<>(sorted.subList(from, to).stream().map(PublicSiteServiceImpl::toItem).toList(),
                p, s, total, (int) ((total + s - 1) / s));
    }

    @Override
    public PublicItemResponse itemBySlug(String tenantId, String slug, String key, String itemSlug,
                                         String authorization) {
        DeploymentEntity d = siteResolver.active(tenantId, slug);
        CollectionResponse c = readableCollection(tenantId, d.getApplicationId(), key, authorization);
        String slugField = StringUtils.hasText(c.slugField()) ? c.slugField() : "slug";
        BlogConstants.Visibility vis = BlogConstants.visibility(c);
        return recordService.search(tenantId, d.getApplicationId(), key, slugField, itemSlug,
                        PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"))).content().stream()
                .filter(r -> itemSlug.equals(String.valueOf(r.data().get(slugField))))
                .filter(r -> vis == null || vis.matches(r.data()))
                .findFirst()
                .map(PublicSiteServiceImpl::toItem)
                .orElseThrow(() -> new ResourceNotFoundException("Item", itemSlug));
    }

    @Override
    public RecordResponse submitForm(String tenantId, String slug, String formKey, RecordRequest request,
                                     String authorization) {
        DeploymentEntity d = siteResolver.active(tenantId, slug);
        KeyValidator.require(formKey, "form key");
        collectionService.find(tenantId, d.getApplicationId(), formKey).ifPresent(c -> {
            if (BlogConstants.COMMENTS.equals(c.key()) && BlogConstants.visibility(c) != null) {
                throw PublicAccessException.forbidden(
                        "Blog comments are submitted via /blog/posts/{postSlug}/comments");
            }
            WritePermission write = WritePermission.valueOf(c.permissions().write());
            if (write == WritePermission.ADMIN) {
                throw PublicAccessException.forbidden("This collection cannot be written from the public site");
            }
            if (write == WritePermission.MEMBERS) {
                memberService.requireActiveMember(tenantId, d.getApplicationId(), authorization);
            }
        });
        return recordService.create(tenantId, d.getApplicationId(), formKey, new RecordRequest(request.data(), null),
                RuleTrigger.ON_SUBMIT);
    }

    private boolean isMember(String tenantId, Long appId, String authorization) {
        if (authorization == null) {
            return false;
        }
        try {
            memberService.requireActiveMember(tenantId, appId, authorization);
            return true;
        } catch (PublicAccessException e) {
            return false;
        }
    }

    static void stripMemberContent(JsonNode snapshot) {
        for (JsonNode page : snapshot.path("pages")) {
            if (page instanceof ObjectNode p) {
                JsonNode settings = p.path("settings");
                if (settings.path("memberOnly").asBoolean(false) || settings.path("membersOnly").asBoolean(false)) {
                    p.putNull("layout");
                    p.put("locked", true);
                } else {
                    stripContainers(p.get("layout"), 0);
                }
            }
        }
        JsonNode site = snapshot.get("site");
        if (site != null) {
            stripContainers(site.get("header"), 0);
            stripContainers(site.get("footer"), 0);
        }
    }

    private static void stripContainers(JsonNode node, int depth) {
        if (!(node instanceof ObjectNode o) || depth > 50) {
            return;
        }
        if ("memberContainer".equals(o.path("type").asString(""))) {
            o.set("children", JsonNodeFactory.instance.arrayNode());
            return;
        }
        for (JsonNode child : o.path("children")) {
            stripContainers(child, depth + 1);
        }
    }

    /** The collection must have a CMS schema whose read permission the caller satisfies. */
    CollectionResponse readableCollection(String tenantId, Long appId, String key, String authorization) {
        KeyValidator.require(key, "collection key");
        CollectionResponse c = collectionService.find(tenantId, appId, key)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", key));
        ReadPermission read = ReadPermission.valueOf(c.permissions().read());
        if (read == ReadPermission.ADMIN) {
            throw PublicAccessException.forbidden("This collection is not public");
        }
        if (read == ReadPermission.MEMBERS) {
            memberService.requireActiveMember(tenantId, appId, authorization);
        }
        return c;
    }

    private static Object sortValue(RecordResponse r, String field) {
        return switch (field) {
            case "id" -> r.id();
            case "createdAt" -> r.createdAt();
            case "updatedAt" -> r.updatedAt();
            default -> r.data().get(field);
        };
    }

    static boolean fieldMatches(Object actual, String expected) {
        if (actual instanceof List<?> list) {
            return list.stream().anyMatch(x -> String.valueOf(x).equals(expected));
        }
        return actual != null && String.valueOf(actual).equals(expected);
    }

    static PublicItemResponse toItem(RecordResponse r) {
        return new PublicItemResponse(r.id(), r.data(), r.createdAt(), r.updatedAt());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static int compareValues(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) {
            return Double.compare(x.doubleValue(), y.doubleValue());
        }
        if (a instanceof Comparable ca && a.getClass().equals(b.getClass())) {
            return ca.compareTo(b);
        }
        return String.valueOf(a).compareToIgnoreCase(String.valueOf(b));
    }

    /** "field", "-field", "field,desc" or "field,asc"; default createdAt descending. */
    record SortSpec(String field, boolean desc) {
        static SortSpec parse(String sort) {
            if (!StringUtils.hasText(sort)) {
                return new SortSpec("createdAt", true);
            }
            String s = sort.trim();
            if (s.startsWith("-")) {
                return new SortSpec(s.substring(1), true);
            }
            String[] parts = s.split(",", 2);
            boolean desc = parts.length == 2 && "desc".equalsIgnoreCase(parts[1].trim());
            return new SortSpec(parts[0].trim(), desc);
        }
    }
}
