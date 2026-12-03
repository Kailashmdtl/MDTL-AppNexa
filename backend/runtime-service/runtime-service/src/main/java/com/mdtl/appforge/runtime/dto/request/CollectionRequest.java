package com.mdtl.appforge.runtime.dto.request;

import com.mdtl.appforge.runtime.constants.CmsEnums.FieldType;
import com.mdtl.appforge.runtime.constants.CmsEnums.ReadPermission;
import com.mdtl.appforge.runtime.constants.CmsEnums.WritePermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * CMS collection schema. On PUT the key in the body is ignored (the path key wins).
 * permissions default to {read: ANYONE, write: ADMIN}.
 */
public record CollectionRequest(
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,100}$", message = "letters, digits, '_' and '-' only (max 100)")
        String key,
        @NotBlank @Size(max = 150) String name,
        @NotNull @Size(max = 200) List<@Valid @NotNull Field> fields,
        Permissions permissions,
        @Size(max = 100) String slugField) {

    public record Field(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{1,100}$", message = "letters, digits, '_' and '-' only")
            String key,
            @Size(max = 150) String label,
            @NotNull FieldType type,
            Boolean required,
            Boolean unique) {
    }

    public record Permissions(ReadPermission read, WritePermission write) {
    }
}
