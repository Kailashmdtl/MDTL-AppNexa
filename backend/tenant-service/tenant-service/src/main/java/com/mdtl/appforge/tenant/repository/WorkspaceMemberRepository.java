package com.mdtl.appforge.tenant.repository;

import com.mdtl.appforge.tenant.constants.MemberRole;
import com.mdtl.appforge.tenant.entity.WorkspaceMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMemberEntity, Long> {

    List<WorkspaceMemberEntity> findByWorkspaceIdOrderByIdAsc(Long workspaceId);

    Optional<WorkspaceMemberEntity> findByWorkspaceIdAndUserId(Long workspaceId, String userId);

    boolean existsByWorkspaceIdAndUserId(Long workspaceId, String userId);

    long countByWorkspaceIdAndRole(Long workspaceId, MemberRole role);

    void deleteByWorkspaceId(Long workspaceId);
}
