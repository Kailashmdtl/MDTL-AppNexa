package com.mdtl.appforge.tenant.service;

import com.mdtl.appforge.tenant.client.UserServiceClient;
import com.mdtl.appforge.tenant.constants.MemberRole;
import com.mdtl.appforge.tenant.dto.request.AddMemberRequest;
import com.mdtl.appforge.tenant.dto.request.WorkspaceRequest;
import com.mdtl.appforge.tenant.dto.response.WorkspaceResponse;
import com.mdtl.appforge.tenant.entity.WorkspaceEntity;
import com.mdtl.appforge.tenant.entity.WorkspaceMemberEntity;
import com.mdtl.appforge.tenant.exception.BusinessRuleException;
import com.mdtl.appforge.tenant.exception.DuplicateResourceException;
import com.mdtl.appforge.tenant.exception.ResourceNotFoundException;
import com.mdtl.appforge.tenant.mapper.WorkspaceMapper;
import com.mdtl.appforge.tenant.repository.WorkspaceMemberRepository;
import com.mdtl.appforge.tenant.repository.WorkspaceRepository;
import com.mdtl.appforge.tenant.security.CurrentUser;
import com.mdtl.appforge.tenant.service.impl.WorkspaceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WorkspaceServiceImplTest {

    private WorkspaceRepository repository;
    private WorkspaceMemberRepository members;
    private TenantService tenantService;
    private UserServiceClient userClient;
    private CurrentUser currentUser;

    @BeforeEach
    void setUp() {
        repository = mock(WorkspaceRepository.class);
        members = mock(WorkspaceMemberRepository.class);
        tenantService = mock(TenantService.class);
        userClient = mock(UserServiceClient.class);
        currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> {
            WorkspaceEntity e = inv.getArgument(0);
            e.setId(10L);
            return e;
        });
        when(members.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private WorkspaceServiceImpl service(boolean validateUsers) {
        return new WorkspaceServiceImpl(repository, members, tenantService, new WorkspaceMapper(), currentUser,
                userClient, validateUsers);
    }

    @Test
    void createGeneratesSlugAndAddsCreatorAsAdmin() {
        when(repository.existsByTenantIdAndSlug("t1", "sales-team")).thenReturn(true);
        WorkspaceResponse r = service(false).create("t1", new WorkspaceRequest("Sales Team", null, null));

        assertThat(r.slug()).isEqualTo("sales-team-2");
        assertThat(r.tenantId()).isEqualTo("t1");
        ArgumentCaptor<WorkspaceMemberEntity> captor = ArgumentCaptor.forClass(WorkspaceMemberEntity.class);
        verify(members).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo("u1");
        assertThat(captor.getValue().getRole()).isEqualTo(MemberRole.ADMIN);
    }

    @Test
    void createInSuspendedTenantFails() {
        doThrow(new BusinessRuleException("Tenant is suspended: t1")).when(tenantService).requireActive("t1");
        assertThatThrownBy(() -> service(false).create("t1", new WorkspaceRequest("X", null, null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void otherTenantSeesNotFound() {
        when(repository.findByIdAndTenantId(1L, "t2")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service(false).get("t2", 1L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void addDuplicateMemberFails() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(new WorkspaceEntity()));
        when(members.existsByWorkspaceIdAndUserId(1L, "u2")).thenReturn(true);
        assertThatThrownBy(() -> service(false).addMember("t1", 1L, new AddMemberRequest("u2", MemberRole.VIEWER)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void addMemberValidatesUserWhenEnabled() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(new WorkspaceEntity()));
        when(userClient.userExists("ghost")).thenReturn(false);
        assertThatThrownBy(() -> service(true).addMember("t1", 1L, new AddMemberRequest("ghost", MemberRole.VIEWER)))
                .isInstanceOf(BusinessRuleException.class);
        when(userClient.userExists("u2")).thenReturn(true);
        assertThat(service(true).addMember("t1", 1L, new AddMemberRequest("u2", MemberRole.DEVELOPER)).role())
                .isEqualTo(MemberRole.DEVELOPER);
    }

    @Test
    void lastAdminCannotBeDemotedOrRemoved() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(new WorkspaceEntity()));
        WorkspaceMemberEntity admin = new WorkspaceMemberEntity();
        admin.setWorkspaceId(1L);
        admin.setUserId("u1");
        admin.setRole(MemberRole.ADMIN);
        when(members.findByWorkspaceIdAndUserId(1L, "u1")).thenReturn(Optional.of(admin));
        when(members.countByWorkspaceIdAndRole(1L, MemberRole.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service(false).changeRole("t1", 1L, "u1", MemberRole.VIEWER))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service(false).removeMember("t1", 1L, "u1"))
                .isInstanceOf(BusinessRuleException.class);

        when(members.countByWorkspaceIdAndRole(1L, MemberRole.ADMIN)).thenReturn(2L);
        assertThat(service(false).changeRole("t1", 1L, "u1", MemberRole.VIEWER).role()).isEqualTo(MemberRole.VIEWER);
    }
}
