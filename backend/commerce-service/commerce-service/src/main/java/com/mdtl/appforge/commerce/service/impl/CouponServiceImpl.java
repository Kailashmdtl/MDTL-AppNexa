package com.mdtl.appforge.commerce.service.impl;

import com.mdtl.appforge.commerce.constants.CommerceEnums.CouponType;
import com.mdtl.appforge.commerce.dto.request.CouponRequest;
import com.mdtl.appforge.commerce.dto.response.CouponResponse;
import com.mdtl.appforge.commerce.entity.CouponEntity;
import com.mdtl.appforge.commerce.exception.BusinessRuleException;
import com.mdtl.appforge.commerce.exception.DuplicateResourceException;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.mapper.CommerceMapper;
import com.mdtl.appforge.commerce.repository.CouponRepository;
import com.mdtl.appforge.commerce.security.CurrentUser;
import com.mdtl.appforge.commerce.service.CouponService;
import com.mdtl.appforge.commerce.service.PricingCalculator;
import com.mdtl.appforge.commerce.service.StoreSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class CouponServiceImpl implements CouponService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final CouponRepository repository;
    private final StoreSettingsService stores;
    private final CommerceMapper mapper;
    private final CurrentUser currentUser;

    public CouponServiceImpl(CouponRepository repository, StoreSettingsService stores, CommerceMapper mapper,
                             CurrentUser currentUser) {
        this.repository = repository;
        this.stores = stores;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    public static String normalize(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    @Override
    @Transactional
    public List<CouponResponse> list(String tenantId, Long appId) {
        stores.requireStore(tenantId, appId);
        return repository.findByTenantIdAndAppIdOrderByCodeAsc(tenantId, appId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    @Transactional
    public CouponResponse get(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        return mapper.toResponse(find(tenantId, appId, id));
    }

    @Override
    @Transactional
    public CouponResponse create(String tenantId, Long appId, CouponRequest request) {
        stores.requireStore(tenantId, appId);
        String code = normalize(request.code());
        if (repository.existsByAppIdAndCode(appId, code)) {
            throw new DuplicateResourceException("A coupon with code '" + code + "' already exists");
        }
        CouponEntity c = new CouponEntity();
        c.setTenantId(tenantId);
        c.setAppId(appId);
        c.setUsedCount(0);
        c.setCreatedAt(Instant.now());
        c.setCreatedBy(currentUser.id());
        apply(c, request, code);
        return mapper.toResponse(repository.saveAndFlush(c));
    }

    @Override
    @Transactional
    public CouponResponse update(String tenantId, Long appId, Long id, CouponRequest request) {
        stores.requireStore(tenantId, appId);
        CouponEntity c = find(tenantId, appId, id);
        String code = normalize(request.code());
        if (repository.existsByAppIdAndCodeAndIdNot(appId, code, id)) {
            throw new DuplicateResourceException("A coupon with code '" + code + "' already exists");
        }
        apply(c, request, code);
        c.setUpdatedAt(Instant.now());
        c.setUpdatedBy(currentUser.id());
        return mapper.toResponse(repository.saveAndFlush(c));
    }

    @Override
    @Transactional
    public void delete(String tenantId, Long appId, Long id) {
        stores.requireStore(tenantId, appId);
        repository.delete(find(tenantId, appId, id));
    }

    private void apply(CouponEntity c, CouponRequest r, String code) {
        if (CouponType.PERCENT.name().equals(r.type()) && r.value().compareTo(HUNDRED) > 0) {
            throw new BusinessRuleException("A PERCENT coupon value must be between 0 and 100");
        }
        if (r.startsAt() != null && r.endsAt() != null && !r.endsAt().isAfter(r.startsAt())) {
            throw new BusinessRuleException("endsAt must be after startsAt");
        }
        c.setCode(code);
        c.setType(r.type());
        c.setValue(PricingCalculator.money(r.value()));
        c.setMinOrder(r.minOrder() == null ? null : PricingCalculator.money(r.minOrder()));
        c.setStartsAt(r.startsAt());
        c.setEndsAt(r.endsAt());
        c.setUsageLimit(r.usageLimit());
        c.setActive(r.active() == null || r.active());
    }

    private CouponEntity find(String tenantId, Long appId, Long id) {
        return repository.findByIdAndTenantIdAndAppId(id, tenantId, appId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
    }
}
