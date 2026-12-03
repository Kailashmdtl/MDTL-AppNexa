package com.mdtl.appforge.tenant.mapper;

import com.mdtl.appforge.tenant.dto.request.WorkspaceRequest;
import com.mdtl.appforge.tenant.dto.response.MemberResponse;
import com.mdtl.appforge.tenant.dto.response.WorkspaceResponse;
import com.mdtl.appforge.tenant.entity.WorkspaceEntity;
import com.mdtl.appforge.tenant.entity.WorkspaceMemberEntity;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceMapper {

    public void apply(WorkspaceEntity e, WorkspaceRequest r) {
        e.setName(r.name().trim());
        e.setDescription(r.description());
    }

    public WorkspaceResponse toResponse(WorkspaceEntity e) {
        return new WorkspaceResponse(e.getId(), e.getTenantId(), e.getName(), e.getSlug(), e.getDescription(),
                e.getCreatedBy(), e.getCreatedAt(), e.getUpdatedBy(), e.getUpdatedAt());
    }

    public MemberResponse toResponse(WorkspaceMemberEntity m) {
        return new MemberResponse(m.getId(), m.getWorkspaceId(), m.getUserId(), m.getRole(), m.getCreatedBy(),
                m.getCreatedAt(), m.getUpdatedAt());
    }
}
