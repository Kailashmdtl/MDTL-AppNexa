package com.mdtl.appforge.commerce.service.impl;

import com.mdtl.appforge.commerce.constants.CommerceEnums.ProductStatus;
import com.mdtl.appforge.commerce.dto.request.ProductRequest;
import com.mdtl.appforge.commerce.dto.response.PageResponse;
import com.mdtl.appforge.commerce.dto.response.ProductResponse;
import com.mdtl.appforge.commerce.entity.CategoryEntity;
import com.mdtl.appforge.commerce.entity.ProductEntity;
import com.mdtl.appforge.commerce.entity.ProductVariantEntity;
import com.mdtl.appforge.commerce.entity.StoreSettingsEntity;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.DuplicateResourceException;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.mapper.CommerceMapper;
import com.mdtl.appforge.commerce.repository.CartRepository;
import com.mdtl.appforge.commerce.repository.CategoryRepository;
import com.mdtl.appforge.commerce.repository.ProductRepository;
import com.mdtl.appforge.commerce.security.CurrentUser;
import com.mdtl.appforge.commerce.service.PricingCalculator;
import com.mdtl.appforge.commerce.service.ProductService;
import com.mdtl.appforge.commerce.service.StoreSettingsService;
import com.mdtl.appforge.commerce.validation.Slugs;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class ProductServiceImpl implements ProductService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository repository;
    private final CategoryRepository categories;
    private final CartRepository carts;
    private final StoreSettingsService stores;
    private final CommerceMapper mapper;
    private final CurrentUser currentUser;

    public ProductServiceImpl(ProductRepository repository, CategoryRepository categories, CartRepository carts,
                              StoreSettingsService stores, CommerceMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.categories = categories;
        this.carts = carts;
        this.stores = stores;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional
    public PageResponse<ProductResponse> list(String tenantId, Long appId, String status, String search,
                                              Long categoryId, int page, int size) {
        stores.requireStore(tenantId, appId);
        Specification<ProductEntity> spec = filter(tenantId, appId, status, search, categoryId);
        return PageResponse.of(repository.findAll(spec, pageable(page, size, Sort.by(Sort.Direction.DESC, "id"))),
                mapper::toResponse);
    }

    @Override
    @Transactional
    public ProductResponse get(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        return mapper.toResponse(find(tenantId, appId, id));
    }

    @Override
    @Transactional
    public ProductResponse create(String tenantId, Long appId, ProductRequest request) {
        StoreSettingsEntity store = stores.requireStore(tenantId, appId);
        String slug = Slugs.of(request.slug(), request.name(), 200);
        if (repository.existsByAppIdAndSlug(appId, slug)) {
            throw new DuplicateResourceException("A product with slug '" + slug + "' already exists");
        }
        ProductEntity p = new ProductEntity();
        p.setTenantId(tenantId);
        p.setAppId(appId);
        p.setCreatedAt(Instant.now());
        p.setCreatedBy(currentUser.id());
        apply(p, request, slug, store);
        return mapper.toResponse(repository.saveAndFlush(p));
    }

    @Override
    @Transactional
    public ProductResponse update(String tenantId, Long appId, Long id, ProductRequest request) {
        StoreSettingsEntity store = stores.requireStore(tenantId, appId);
        ProductEntity p = find(tenantId, appId, id);
        String slug = Slugs.of(request.slug(), request.name(), 200);
        if (repository.existsByAppIdAndSlugAndIdNot(appId, slug, id)) {
            throw new DuplicateResourceException("A product with slug '" + slug + "' already exists");
        }
        apply(p, request, slug, store);
        p.setUpdatedAt(Instant.now());
        p.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.saveAndFlush(p));
    }

    @Override
    @Transactional
    public void delete(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        ProductEntity p = find(tenantId, appId, id);
        carts.deleteItemsOfProduct(id);
        repository.delete(p);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> publicList(Long appId, String category, String search, String sort,
                                                    int page, int size) {
        Long categoryId = null;
        if (category != null && !category.isBlank()) {
            Optional<CategoryEntity> c = categories.findByAppIdAndSlug(appId, category.trim());
            if (c.isEmpty() && category.trim().matches("\\d{1,18}")) {
                c = categories.findById(Long.valueOf(category.trim())).filter(x -> x.getAppId().equals(appId));
            }
            if (c.isEmpty()) {
                return new PageResponse<>(List.of(), Math.max(page, 0), clampSize(size), 0, 0);
            }
            categoryId = c.get().getId();
        }
        Specification<ProductEntity> spec = filter(null, appId, ProductStatus.ACTIVE.name(), search, categoryId);
        return PageResponse.of(repository.findAll(spec, pageable(page, size, sortOf(sort))), mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse publicGet(Long appId, String slug) {
        return repository.findByAppIdAndSlugAndStatus(appId, slug, ProductStatus.ACTIVE.name())
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Product", slug));
    }

    static Sort sortOf(String sort) {
        if (sort == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        }
        return switch (sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price").and(Sort.by("id"));
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price").and(Sort.by("id"));
            case "name_asc" -> Sort.by(Sort.Direction.ASC, "name").and(Sort.by("id"));
            case "name_desc" -> Sort.by(Sort.Direction.DESC, "name").and(Sort.by("id"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        };
    }

    private static int clampSize(int size) {
        return Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    }

    private static Pageable pageable(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), clampSize(size), sort);
    }

    private static Specification<ProductEntity> filter(String tenantId, Long appId, String status, String search,
                                                       Long categoryId) {
        return (root, query, cb) -> {
            List<Predicate> and = new ArrayList<>();
            and.add(cb.equal(root.get("appId"), appId));
            if (tenantId != null) {
                and.add(cb.equal(root.get("tenantId"), tenantId));
            }
            if (status != null && !status.isBlank()) {
                and.add(cb.equal(root.get("status"), status.trim().toUpperCase(Locale.ROOT)));
            }
            if (search != null && !search.isBlank()) {
                String like = "%" + escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
                and.add(cb.or(cb.like(cb.lower(root.get("name")), like, '\\'),
                        cb.like(cb.lower(root.get("sku")), like, '\\')));
            }
            if (categoryId != null) {
                and.add(cb.isMember(categoryId, root.<Collection<Long>>get("categoryIds")));
            }
            return cb.and(and.toArray(new Predicate[0]));
        };
    }

    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private void apply(ProductEntity p, ProductRequest r, String slug, StoreSettingsEntity store) {
        String currency = r.currency() == null ? store.getCurrency() : r.currency();
        if (!currency.equals(store.getCurrency())) {
            throw new BusinessRuleException("Product currency must be the store currency " + store.getCurrency());
        }
        Set<Long> categoryIds = r.categoryIds() == null ? new LinkedHashSet<>() : new LinkedHashSet<>(r.categoryIds());
        if (!categoryIds.isEmpty()
                && categories.countByTenantIdAndAppIdAndIdIn(p.getTenantId(), p.getAppId(), categoryIds)
                != categoryIds.size()) {
            throw new BusinessRuleException("Unknown category id in categoryIds");
        }
        List<ProductRequest.OptionRequest> options = r.options() == null ? List.of() : r.options();
        Map<String, Set<String>> allowed = new LinkedHashMap<>();
        for (ProductRequest.OptionRequest o : options) {
            if (allowed.put(o.name(), new LinkedHashSet<>(o.values())) != null) {
                throw new BusinessRuleException("Duplicate option name: " + o.name());
            }
        }
        p.setName(r.name().trim());
        p.setSlug(slug);
        p.setDescription(r.description());
        p.setImagesJson(mapper.write(r.images() == null ? List.of() : r.images()));
        p.setPrice(PricingCalculator.money(r.price()));
        p.setCompareAtPrice(r.compareAtPrice() == null ? null : PricingCalculator.money(r.compareAtPrice()));
        p.setCurrency(currency);
        p.setSku(r.sku());
        p.setTrackInventory(Boolean.TRUE.equals(r.trackInventory()));
        p.setStock(r.stock() == null ? 0 : r.stock());
        p.setStatus(r.status() == null ? ProductStatus.DRAFT.name() : r.status());
        p.getCategoryIds().clear();
        p.getCategoryIds().addAll(categoryIds);
        p.setOptionsJson(mapper.write(options.stream()
                .map(o -> new ProductResponse.Option(o.name(), o.values())).toList()));
        applyVariants(p, r.variants() == null ? List.of() : r.variants(), allowed);
    }

    private void applyVariants(ProductEntity p, List<ProductRequest.VariantRequest> requested,
                               Map<String, Set<String>> allowed) {
        Map<Long, ProductVariantEntity> existing = new HashMap<>();
        p.getVariants().forEach(v -> existing.put(v.getId(), v));
        List<ProductVariantEntity> keep = new ArrayList<>();
        Set<Map<String, String>> combos = new HashSet<>();
        for (ProductRequest.VariantRequest vr : requested) {
            Map<String, String> values = vr.optionValues() == null ? Map.of() : vr.optionValues();
            for (Map.Entry<String, String> e : values.entrySet()) {
                Set<String> legal = allowed.get(e.getKey());
                if (legal == null || !legal.contains(e.getValue())) {
                    throw new BusinessRuleException("Variant option " + e.getKey() + "=" + e.getValue()
                            + " is not one of the product options");
                }
            }
            if (!combos.add(values)) {
                throw new BusinessRuleException("Two variants have the same option values " + values);
            }
            ProductVariantEntity v;
            if (vr.id() != null) {
                v = existing.get(vr.id());
                if (v == null) {
                    throw new BusinessRuleException("Variant " + vr.id() + " does not belong to this product");
                }
            } else {
                v = new ProductVariantEntity();
                v.setProduct(p);
            }
            v.setSku(vr.sku());
            v.setOptionValuesJson(mapper.write(new TreeMap<>(values)));
            v.setPrice(vr.price() == null ? null : PricingCalculator.money(vr.price()));
            v.setStock(vr.stock() == null ? 0 : vr.stock());
            keep.add(v);
        }
        p.getVariants().removeIf(v -> !keep.contains(v));
        for (ProductVariantEntity v : keep) {
            if (!p.getVariants().contains(v)) {
                p.getVariants().add(v);
            }
        }
    }

    private ProductEntity find(String tenantId, Long appId, Long id) {
        return repository.findByIdAndTenantIdAndAppId(id, tenantId, appId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }
}
