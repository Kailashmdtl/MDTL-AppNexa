package com.mdtl.appforge.identity.mapper;

import com.mdtl.appforge.identity.dto.response.RoleResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import com.mdtl.appforge.identity.entity.RoleEntity;
import com.mdtl.appforge.identity.entity.UserEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/** Never exposes password_hash. */
@Component
public class UserMapper {

    public UserResponse toResponse(UserEntity e) {
        return new UserResponse(e.getId(), e.getTenantId(), e.getUsername(), e.getEmail(), e.getDisplayName(),
                e.isEnabled(), roleCodes(e), e.getLastLoginAt(), e.getCreatedBy(), e.getCreatedAt(),
                e.getUpdatedBy(), e.getUpdatedAt());
    }

    public RoleResponse toResponse(RoleEntity r) {
        return new RoleResponse(r.getId(), r.getCode(), r.getDescription());
    }

    public List<String> roleCodes(UserEntity e) {
        return e.getRoles().stream().map(RoleEntity::getCode).sorted().toList();
    }
}
