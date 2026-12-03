package com.mdtl.appforge.reporting.mapper;

import com.mdtl.appforge.reporting.dto.request.ReportDefinition;
import com.mdtl.appforge.reporting.dto.request.ReportRequest;
import com.mdtl.appforge.reporting.dto.response.ReportResponse;
import com.mdtl.appforge.reporting.entity.ReportEntity;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ReportMapper {

    private final JsonCodec json;

    public ReportMapper(JsonCodec json) {
        this.json = json;
    }

    public ReportEntity toEntity(ReportRequest r) {
        ReportEntity e = new ReportEntity();
        update(e, r);
        return e;
    }

    public void update(ReportEntity e, ReportRequest r) {
        e.setApplicationId(r.applicationId());
        e.setName(r.name().trim());
        e.setDescription(r.description());
        e.setQueryId(r.queryId());
        e.setDefaultParamsJson(json.write(r.defaultParams()));
        e.setDefinitionJson(json.write(r.definition()));
    }

    public ReportDefinition definition(ReportEntity e) {
        ReportDefinition d = json.read(e.getDefinitionJson(), ReportDefinition.class);
        return d == null ? ReportDefinition.empty() : d;
    }

    public Map<String, Object> defaultParams(ReportEntity e) {
        Map<String, Object> p = json.readMap(e.getDefaultParamsJson());
        return p == null ? Map.of() : p;
    }

    public ReportResponse toResponse(ReportEntity e) {
        ReportDefinition d = definition(e);
        return new ReportResponse(e.getId(), e.getTenantId(), e.getApplicationId(), e.getName(), e.getDescription(),
                e.getQueryId(), defaultParams(e), d.columnsOrEmpty(), d.filtersOrEmpty(), d.sortOrEmpty(),
                d.grouping(), e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }
}
