package com.mdtl.appforge.application.service;

import com.mdtl.appforge.application.client.UserServiceClient;
import com.mdtl.appforge.application.constants.AppEnvironment;
import com.mdtl.appforge.application.constants.ApplicationStatus;
import com.mdtl.appforge.application.dto.request.CreateApplicationRequest;
import com.mdtl.appforge.application.dto.response.ApplicationResponse;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import com.mdtl.appforge.application.exception.BusinessRuleException;
import com.mdtl.appforge.application.exception.DuplicateResourceException;
import com.mdtl.appforge.application.exception.ResourceNotFoundException;
import com.mdtl.appforge.application.mapper.ApplicationMapper;
import com.mdtl.appforge.application.repository.ApplicationRepository;
import com.mdtl.appforge.application.security.CurrentUser;
import com.mdtl.appforge.application.service.impl.ApplicationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ApplicationServiceImplTest {

    private ApplicationRepository repository;
    private ApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(ApplicationRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new ApplicationServiceImpl(repository, new ApplicationMapper(), currentUser,
                mock(UserServiceClient.class), false);
    }

    @Test
    void createGeneratesUniqueSlugAndStartsAsDraft() {
        when(repository.existsByTenantIdAndSlug("t1", "leave-request")).thenReturn(true);
        when(repository.existsByTenantIdAndSlug("t1", "leave-request-2")).thenReturn(false);

        ApplicationResponse r = service.create("t1",
                new CreateApplicationRequest("Leave Request", null, null, null, null, null, null, null, null, null, null, null, null));

        assertThat(r.slug()).isEqualTo("leave-request-2");
        assertThat(r.status()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(r.ownerId()).isEqualTo("u1");
        assertThat(r.tenantId()).isEqualTo("t1");
    }

    @Test
    void createRejectsDuplicateExplicitSlug() {
        when(repository.existsByTenantIdAndSlug("t1", "crm")).thenReturn(true);
        assertThatThrownBy(() -> service.create("t1",
                new CreateApplicationRequest("CRM", "crm", null, null, null, null, null, null, null, null, null, null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void publishTwiceIncrementsVersion() {
        ApplicationEntity e = entity(ApplicationStatus.DRAFT);
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));

        service.publish("t1", 1L);
        assertThat(e.getCurrentVersion()).isEqualTo(1);
        service.changeStatus("t1", 1L, ApplicationStatus.DRAFT);
        service.publish("t1", 1L);
        assertThat(e.getCurrentVersion()).isEqualTo(2);
        assertThat(e.getStatus()).isEqualTo(ApplicationStatus.PUBLISHED);
    }

    @Test
    void archivedCannotBePublishedDirectly() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(entity(ApplicationStatus.ARCHIVED)));
        assertThatThrownBy(() -> service.publish("t1", 1L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void publishedCannotBeDeleted() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(entity(ApplicationStatus.PUBLISHED)));
        assertThatThrownBy(() -> service.delete("t1", 1L)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    void otherTenantSeesNotFound() {
        when(repository.findByIdAndTenantId(eq(1L), eq("t2"))).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("t2", 1L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createAppliesDefaultsForNewFields() {
        ApplicationResponse r = service.create("t1",
                new CreateApplicationRequest("CRM", "crm", null, null, null, null, null, null, null, null, null, null, null));
        assertThat(r.category()).isEqualTo("Custom");
        assertThat(r.environment()).isEqualTo(AppEnvironment.DEVELOPMENT);
        assertThat(r.folder()).isEqualTo("My applications");
    }

    @Test
    void duplicateCreatesDraftCopyWithUniqueSlug() {
        ApplicationEntity e = entity(ApplicationStatus.PUBLISHED);
        e.setFolder("Finance");
        e.setRequirements("must do X");
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));
        when(repository.existsByTenantIdAndSlug("t1", "app-copy")).thenReturn(true);
        when(repository.existsByTenantIdAndSlug("t1", "app-copy-2")).thenReturn(false);

        ApplicationResponse r = service.duplicate("t1", 1L);

        assertThat(r.name()).isEqualTo("App Copy");
        assertThat(r.slug()).isEqualTo("app-copy-2");
        assertThat(r.status()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(r.folder()).isEqualTo("Finance");
        assertThat(r.requirements()).isEqualTo("must do X");
        assertThat(r.currentVersion()).isEqualTo(1);
    }

    @Test
    void updateRequirementsStoresTextAndRejectsArchived() {
        ApplicationEntity e = entity(ApplicationStatus.DRAFT);
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));
        assertThat(service.updateRequirements("t1", 1L, "R1").requirements()).isEqualTo("R1");

        e.setStatus(ApplicationStatus.ARCHIVED);
        assertThatThrownBy(() -> service.updateRequirements("t1", 1L, "R2"))
                .isInstanceOf(BusinessRuleException.class);
    }

    private static ApplicationEntity entity(ApplicationStatus status) {
        ApplicationEntity e = new ApplicationEntity();
        e.setId(1L);
        e.setTenantId("t1");
        e.setName("App");
        e.setSlug("app");
        e.setStatus(status);
        return e;
    }
}
