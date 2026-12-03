package com.mdtl.appforge.tenant.service;

import com.mdtl.appforge.tenant.constants.MemberRole;
import com.mdtl.appforge.tenant.dto.request.AddMemberRequest;
import com.mdtl.appforge.tenant.dto.request.WorkspaceRequest;
import com.mdtl.appforge.tenant.dto.response.MemberResponse;
import com.mdtl.appforge.tenant.dto.response.PageResponse;
import com.mdtl.appforge.tenant.dto.response.WorkspaceResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface WorkspaceService {

    WorkspaceResponse create(String tenantId, WorkspaceRequest request);

    WorkspaceResponse get(String tenantId, Long id);

    PageResponse<WorkspaceResponse> search(String tenantId, String search, Pageable pageable);

    WorkspaceResponse update(String tenantId, Long id, WorkspaceRequest request);

    void delete(String tenantId, Long id);

    List<MemberResponse> listMembers(String tenantId, Long workspaceId);

    MemberResponse addMember(String tenantId, Long workspaceId, AddMemberRequest request);

    MemberResponse changeRole(String tenantId, Long workspaceId, String userId, MemberRole role);

    void removeMember(String tenantId, Long workspaceId, String userId);
}
