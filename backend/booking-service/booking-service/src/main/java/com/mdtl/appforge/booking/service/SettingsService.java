package com.mdtl.appforge.booking.service;

import com.mdtl.appforge.booking.dto.request.SettingsRequest;
import com.mdtl.appforge.booking.dto.response.SettingsResponse;
import com.mdtl.appforge.booking.entity.BookingSettingsEntity;

public interface SettingsService {

    SettingsResponse get(String tenantId, Long appId);

    SettingsResponse update(String tenantId, Long appId, SettingsRequest request);

    /** Stored settings or defaults (never persisted by this call). */
    BookingSettingsEntity effective(Long appId);
}
