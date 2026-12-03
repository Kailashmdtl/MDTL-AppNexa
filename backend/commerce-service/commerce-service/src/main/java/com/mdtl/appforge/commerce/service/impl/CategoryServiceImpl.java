package com.mdtl.appforge.commerce.service.impl;

import com.mdtl.appforge.commerce.dto.request.CategoryRequest;
import com.mdtl.appforge.commerce.dto.response.CategoryResponse;
import com.mdtl.appforge.commerce.entity.CategoryEntity;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.DuplicateResourceException;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.mapper.CommerceMapper;
import com.mdtl.appforge.commerce.repository.CategoryRepository;
import com.mdtl.appforge.commerce.repository.ProductRepository;
import com.mdtl.appforge.commerce.security.CurrentUser;
import com.mdtl.appforge.commerce.service.CategoryService;
import com.mdtl.appforge.commerce.service.StoreSettingsService;
import com.mdtl.appforge.commerce.validation.Slugs;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository repository;
    private final ProductRepository products;
    private final StoreSettingsService stores;
    private final CommerceMapper mapper;
    private final CurrentUser currentUser;

    public CategoryServiceImpl(CategoryRepository repository, ProductRepository products,
                               StoreSettingsService stores, CommerceMapper mapper, CurrentUser currentUser) {
        this.repository = repository;
        this.products = products;
        this.stores = stores;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional
    public List<CategoryResponse> list(String tenantId, Long appId) {
        stores.requireStore(tenantId, appId);
        return repository.findByTenantIdAndAppIdOrderByNameAsc(tenantId, appId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    @Transactional
    public CategoryResponse get(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        return mapper.toResponse(find(tenantId, appId, id));
    }

    @Override
    @Transactional
    public CategoryResponse create(String tenantId, Long appId, CategoryRequest request) {
        stores.requireStore(tenantId, appId);
        String slug = Slugs.of(request.slug(), request.name(), 150);
        if (repository.existsByAppIdAndSlug(appId, slug)) {
            throw new DuplicateResourceException("A category with slug '" + slug + "' already exists");
        }
        CategoryEntity c = new CategoryEntity();
        c.setTenantId(tenantId);
        c.setAppId(appId);
        c.setCreatedAt(Instant.now());
        c.setCreatedBy(currentUser.id());
        apply(c, request, slug, tenantId, appId);
        return mapper.toResponse(repository.saveAndFlush(c));
    }

    @Override
    @Transactional
    public CategoryResponse update(String tenantId, Long appId, Long id, CategoryRequest request) {
        stores.requireStore(tenantId, appId);
        CategoryEntity c = find(tenantId, appId, id);
        String slug = Slugs.of(request.slug(), request.name(), 150);
        if (repository.existsByAppIdAndSlugAndIdNot(appId, slug, id)) {
            throw new DuplicateResourceException("A category with slug '" + slug + "' already exists");
        }
        apply(c, request, slug, tenantId, appId);
        c.setUpdatedAt(Instant.now());
        c.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.saveAndFlush(c));
    }

    @Override
    @Transactional
    public void delete(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        CategoryEntity c = find(tenantId, appId, id);
        if (repository.existsByParentId(id)) {
            throw new BusinessRuleException("Category has sub-categories; move or delete them first");
        }
        products.unlinkCategory(id);
        repository.delete(c);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> publicList(Long appId) {
        return repository.findByAppIdOrderByNameAsc(appId).stream().map(mapper::toResponse).toList();
    }

    private void apply(CategoryEntity c, CategoryRequest request, String slug, String tenantId, Long appId) {
        if (request.parentId() != null) {
            if (request.parentId().equals(c.getId())) {
                throw new BusinessRuleException("A category cannot be its own parent");
            }
            CategoryEntity parent = repository.findByIdAndTenantIdAndAppId(request.parentId(), tenantId, appId)
                    .orElseThrow(() -> new BusinessRuleException("Parent category not found: " + request.parentId()));
            // Walk up from the new parent: reaching this category would create a cycle.
            Set<Long> seen = new HashSet<>();
            CategoryEntity cursor = parent;
            while (cursor != null && seen.add(cursor.getId())) {
                if (cursor.getId().equals(c.getId())) {
                    throw new BusinessRuleException("Category parent would create a cycle");
                }
                cursor = cursor.getParentId() == null ? null : repository.findById(cursor.getParentId()).orElse(null);
            }
        }
        c.setName(request.name().trim());
        c.setSlug(slug);
        c.setParentId(request.parentId());
    }

    private CategoryEntity find(String tenantId, Long appId, Long id) {
        return repository.findByIdAndTenantIdAndAppId(id, tenantId, appId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }
}
