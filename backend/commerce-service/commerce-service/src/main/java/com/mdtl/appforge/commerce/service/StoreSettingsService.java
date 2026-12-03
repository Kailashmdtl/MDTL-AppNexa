package com.mdtl.appforge.commerce.service;

import com.mdtl.appforge.commerce.dto.request.SettingsRequest;
import com.mdtl.appforge.commerce.dto.response.SettingsResponse;
import com.mdtl.appforge.commerce.entity.StoreSettingsEntity;

import java.util.Optional;

public interface StoreSettingsService {

    SettingsResponse get(String tenantId, Long appId);

    SettingsResponse update(String tenantId, Long appId, SettingsRequest request);

    /**
     * The store of an app for admin calls: created with defaults on first use (INR, 0% tax, free shipping);
     * 404 when the app's store belongs to another tenant.
     */
    StoreSettingsEntity requireStore(String tenantId, Long appId);

    /** The store for public calls; empty until an admin has set it up. */
    Optional<StoreSettingsEntity> publicStore(Long appId);
}
