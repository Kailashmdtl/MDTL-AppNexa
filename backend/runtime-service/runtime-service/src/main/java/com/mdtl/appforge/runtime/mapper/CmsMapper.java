package com.mdtl.appforge.runtime.mapper;

import com.mdtl.appforge.runtime.constants.CmsEnums.ReadPermission;
import com.mdtl.appforge.runtime.constants.CmsEnums.WritePermission;
import com.mdtl.appforge.runtime.dto.request.CollectionRequest;
import com.mdtl.appforge.runtime.dto.response.CollectionResponse;
import com.mdtl.appforge.runtime.dto.response.MemberResponse;
import com.mdtl.appforge.runtime.dto.response.PublicItemResponse;
import com.mdtl.appforge.runtime.entity.CollectionEntity;
import com.mdtl.appforge.runtime.entity.RecordEntity;
import com.mdtl.appforge.runtime.entity.SiteMemberEntity;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

/** Entity to DTO mapping for CMS collections, site members and public items. */
@Component
public class CmsMapper {

    private static final TypeReference<List<CollectionResponse.FieldDef>> FIELDS = new TypeReference<>() {
    };
    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {
    };
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public CmsMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    public List<CollectionResponse.FieldDef> toFieldDefs(List<CollectionRequest.Field> fields) {
        return fields.stream().map(f -> new CollectionResponse.FieldDef(f.key(),
                f.label() == null || f.label().isBlank() ? f.key() : f.label().trim(), f.type().name(),
                Boolean.TRUE.equals(f.required()), Boolean.TRUE.equals(f.unique()))).toList();
    }

    public CollectionResponse.Permissions toPermissions(CollectionRequest.Permissions p) {
        ReadPermission read = p == null || p.read() == null ? ReadPermission.ANYONE : p.read();
        WritePermission write = p == null || p.write() == null ? WritePermission.ADMIN : p.write();
        return new CollectionResponse.Permissions(read.name(), write.name());
    }

    public CollectionResponse toResponse(CollectionEntity e) {
        return new CollectionResponse(e.getId(), e.getAppId(), e.getKey(), e.getName(),
                objectMapper.readValue(e.getFieldsJson(), FIELDS),
                objectMapper.readValue(e.getPermissionsJson(), CollectionResponse.Permissions.class),
                e.getSlugField(), e.getCreatedAt(), e.getUpdatedAt());
    }

    public MemberResponse toResponse(SiteMemberEntity e) {
        List<String> roles = e.getRolesJson() == null ? List.of() : objectMapper.readValue(e.getRolesJson(), STRINGS);
        return new MemberResponse(e.getId(), e.getAppId(), e.getEmail(), e.getDisplayName(), e.getStatus(), roles,
                e.getCreatedAt(), e.getLastLoginAt());
    }

    public PublicItemResponse toPublicItem(RecordEntity r) {
        return new PublicItemResponse(r.getId(), objectMapper.readValue(r.getData(), MAP), r.getCreatedAt(),
                r.getUpdatedAt());
    }
}
