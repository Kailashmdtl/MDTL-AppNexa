package com.mdtl.appforge.identity.service;

import com.mdtl.appforge.identity.dto.request.CreateUserRequest;
import com.mdtl.appforge.identity.dto.request.UpdateUserRequest;
import com.mdtl.appforge.identity.dto.response.PageResponse;
import com.mdtl.appforge.identity.dto.response.RoleResponse;
import com.mdtl.appforge.identity.dto.response.UserResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Set;

public interface UserService {

    UserResponse create(String tenantId, CreateUserRequest request);

    UserResponse get(String tenantId, Long id);

    PageResponse<UserResponse> search(String tenantId, Boolean enabled, String search, Pageable pageable);

    UserResponse update(String tenantId, Long id, UpdateUserRequest request);

    UserResponse setEnabled(String tenantId, Long id, boolean enabled);

    UserResponse assignRoles(String tenantId, Long id, Set<String> roles);

    void resetPassword(String tenantId, Long id, String newPassword);

    List<RoleResponse> roles();
}
