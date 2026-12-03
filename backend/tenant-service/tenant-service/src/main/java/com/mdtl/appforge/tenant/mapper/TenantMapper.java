package com.mdtl.appforge.tenant.mapper;

import com.mdtl.appforge.tenant.dto.request.CreateTenantRequest;
import com.mdtl.appforge.tenant.dto.request.UpdateTenantRequest;
import com.mdtl.appforge.tenant.dto.response.TenantResponse;
import com.mdtl.appforge.tenant.entity.TenantEntity;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {

    public TenantEntity toEntity(CreateTenantRequest r) {
        TenantEntity e = new TenantEntity();
        e.setName(r.name().trim());
        if (r.plan() != null) {
            e.setPlan(r.plan());
        }
        if (r.defaultLocale() != null) {
            e.setDefaultLocale(r.defaultLocale());
        }
        if (r.timezone() != null) {
            e.setTimezone(r.timezone());
        }
        e.setLogoUrl(r.logoUrl());
        e.setPrimaryColor(r.primaryColor());
        return e;
    }

    public void update(TenantEntity e, UpdateTenantRequest r) {
        e.setName(r.name().trim());
        if (r.plan() != null) {
            e.setPlan(r.plan());
        }
        if (r.defaultLocale() != null) {
            e.setDefaultLocale(r.defaultLocale());
        }
        if (r.timezone() != null) {
            e.setTimezone(r.timezone());
        }
        e.setLogoUrl(r.logoUrl());
        e.setPrimaryColor(r.primaryColor());
    }

    public TenantResponse toResponse(TenantEntity e) {
        return new TenantResponse(e.getId(), e.getCode(), e.getName(), e.getStatus(), e.getPlan(),
                e.getDefaultLocale(), e.getTimezone(), e.getLogoUrl(), e.getPrimaryColor(),
                e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }
}
