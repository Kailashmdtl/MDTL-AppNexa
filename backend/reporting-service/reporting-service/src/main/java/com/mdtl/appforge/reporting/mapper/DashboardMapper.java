package com.mdtl.appforge.reporting.mapper;

import com.mdtl.appforge.reporting.dto.request.DashboardLayout;
import com.mdtl.appforge.reporting.dto.request.DashboardRequest;
import com.mdtl.appforge.reporting.dto.response.DashboardResponse;
import com.mdtl.appforge.reporting.entity.DashboardEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DashboardMapper {

    private final JsonCodec json;

    public DashboardMapper(JsonCodec json) {
        this.json = json;
    }

    public DashboardEntity toEntity(DashboardRequest r) {
        DashboardEntity e = new DashboardEntity();
        update(e, r);
        return e;
    }

    public void update(DashboardEntity e, DashboardRequest r) {
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setLayoutJson(json.write(r.layout() == null ? new DashboardLayout(12, List.of()) : r.layout()));
    }

    public DashboardLayout layout(DashboardEntity e) {
        DashboardLayout l = json.read(e.getLayoutJson(), DashboardLayout.class);
        return l == null ? new DashboardLayout(12, List.of()) : l;
    }

    public DashboardResponse toResponse(DashboardEntity e) {
        return new DashboardResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getDescription(),
                layout(e), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }
}
