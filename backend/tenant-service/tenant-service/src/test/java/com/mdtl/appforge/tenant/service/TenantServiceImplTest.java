package com.mdtl.appforge.tenant.service;

import com.mdtl.appforge.tenant.constants.TenantStatus;
import com.mdtl.appforge.tenant.dto.request.CreateTenantRequest;
import com.mdtl.appforge.tenant.dto.response.TenantResponse;
import com.mdtl.appforge.tenant.entity.TenantEntity;
import com.mdtl.appforge.tenant.exception.BusinessRuleException;
import com.mdtl.appforge.tenant.exception.DuplicateResourceException;
import com.mdtl.appforge.tenant.mapper.TenantMapper;
import com.mdtl.appforge.tenant.repository.TenantRepository;
import com.mdtl.appforge.tenant.repository.WorkspaceRepository;
import com.mdtl.appforge.tenant.security.CurrentUser;
import com.mdtl.appforge.tenant.service.impl.TenantServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TenantServiceImplTest {

    private TenantRepository repository;
    private WorkspaceRepository workspaceRepository;
    private TenantServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(TenantRepository.class);
        workspaceRepository = mock(WorkspaceRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new TenantServiceImpl(repository, workspaceRepository, new TenantMapper(), currentUser);
    }

    @Test
    void createGeneratesUniqueCodeAndDefaults() {
        when(repository.existsByCode("acme")).thenReturn(true);
        TenantResponse r = service.create(new CreateTenantRequest(null, "Acme", null, null, null, null, null));
        assertThat(r.code()).isEqualTo("acme-2");
        assertThat(r.status()).isEqualTo(TenantStatus.ACTIVE);
        assertThat(r.plan()).isEqualTo("FREE");
        assertThat(r.timezone()).isEqualTo("UTC");
        assertThat(r.createdBy()).isEqualTo("u1");
    }

    @Test
    void createRejectsDuplicateExplicitCode() {
        when(repository.existsByCode("acme")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new CreateTenantRequest("acme", "Acme", null, null, null, null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void suspendAndActivate() {
        TenantEntity e = tenant("acme");
        when(repository.findById(2L)).thenReturn(Optional.of(e));
        assertThat(service.changeStatus(2L, TenantStatus.SUSPENDED).status()).isEqualTo(TenantStatus.SUSPENDED);
        assertThatThrownBy(() -> service.requireActive("acme")).isInstanceOf(BusinessRuleException.class);
        assertThat(service.changeStatus(2L, TenantStatus.ACTIVE).status()).isEqualTo(TenantStatus.ACTIVE);
    }

    @Test
    void defaultTenantCannotBeSuspendedOrDeleted() {
        TenantEntity def = tenant("default");
        when(repository.findById(1L)).thenReturn(Optional.of(def));
        assertThatThrownBy(() -> service.changeStatus(1L, TenantStatus.SUSPENDED))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    void tenantWithWorkspacesCannotBeDeleted() {
        TenantEntity acme = tenant("acme");
        when(repository.findById(2L)).thenReturn(Optional.of(acme));
        when(workspaceRepository.countByTenantId("acme")).thenReturn(3L);
        assertThatThrownBy(() -> service.delete(2L)).isInstanceOf(BusinessRuleException.class);
    }

    private TenantEntity tenant(String code) {
        TenantEntity e = new TenantEntity();
        e.setId(code.equals("default") ? 1L : 2L);
        e.setCode(code);
        e.setName(code);
        when(repository.findByCode(code)).thenReturn(Optional.of(e));
        return e;
    }
}
