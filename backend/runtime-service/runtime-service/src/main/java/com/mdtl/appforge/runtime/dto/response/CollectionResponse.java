package com.mdtl.appforge.runtime.dto.response;

import java.time.Instant;
import java.util.List;

/** fields = [{key,label,type,required,unique}], permissions = {read, write}. */
public record CollectionResponse(
        Long id,
        Long appId,
        String key,
        String name,
        List<FieldDef> fields,
        Permissions permissions,
        String slugField,
        Instant createdAt,
        Instant updatedAt) {

    public record FieldDef(String key, String label, String type, boolean required, boolean unique) {
    }

    public record Permissions(String read, String write) {
    }
}
