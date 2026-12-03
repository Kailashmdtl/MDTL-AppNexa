package com.mdtl.appforge.commerce.service.impl;

import com.mdtl.appforge.commerce.dto.request.SettingsRequest;
import com.mdtl.appforge.commerce.dto.response.SettingsResponse;
import com.mdtl.appforge.commerce.entity.StoreSettingsEntity;
import com.mdtl.appforge.commerce.exception.ResourceNotFoundException;
import com.mdtl.appforge.commerce.mapper.CommerceMapper;
import com.mdtl.appforge.commerce.repository.StoreSettingsRepository;
import com.mdtl.appforge.commerce.security.CurrentUser;
import com.mdtl.appforge.commerce.service.PricingCalculator;
import com.mdtl.appforge.commerce.service.StoreSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Service
public class StoreSettingsServiceImpl implements StoreSettingsService {

    public static final String DEFAULT_CURRENCY = "INR";

    private final StoreSettingsRepository repository;
    private final CommerceMapper mapper;
    private final CurrentUser currentUser;

    public StoreSettingsServiceImpl(StoreSettingsRepository repository, CommerceMapper mapper,
                                    CurrentUser currentUser) {
        this.repository = repository;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional
    public SettingsResponse get(String tenantId, Long appId) {
        return mapper.toResponse(requireStore(tenantId, appId));
    }

    @Override
    @Transactional
    public SettingsResponse update(String tenantId, Long appId, SettingsRequest request) {
        StoreSettingsEntity s = requireStore(tenantId, appId);
        s.setCurrency(request.currency());
        s.setTaxPercent(PricingCalculator.money(request.taxPercent()));
        s.setShippingFee(PricingCalculator.money(request.shippingFee()));
        s.setFreeShippingOver(request.freeShippingOver() == null ? null
                : PricingCalculator.money(request.freeShippingOver()));
        s.setUpdatedBy(currentUser.id());
        s.setUpdatedAt(Instant.now());
        return mapper.toResponse(repository.saveAndFlush(s));
    }

    @Override
    @Transactional
    public StoreSettingsEntity requireStore(String tenantId, Long appId) {
        Optional<StoreSettingsEntity> existing = repository.findByAppId(appId);
        if (existing.isPresent()) {
            if (!existing.get().getTenantId().equals(tenantId)) {
                throw new ResourceNotFoundException("Store", appId);
            }
            return existing.get();
        }
        StoreSettingsEntity s = new StoreSettingsEntity();
        s.setTenantId(tenantId);
        s.setAppId(appId);
        s.setCurrency(DEFAULT_CURRENCY);
        s.setTaxPercent(PricingCalculator.money(BigDecimal.ZERO));
        s.setShippingFee(PricingCalculator.money(BigDecimal.ZERO));
        s.setUpdatedAt(Instant.now());
        s.setUpdatedBy(currentUser.id());
        return repository.saveAndFlush(s);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoreSettingsEntity> publicStore(Long appId) {
        return repository.findByAppId(appId);
    }
}
