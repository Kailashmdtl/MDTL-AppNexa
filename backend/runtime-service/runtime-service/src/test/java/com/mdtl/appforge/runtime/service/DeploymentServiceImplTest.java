package com.mdtl.appforge.runtime.service;

import com.mdtl.appforge.runtime.constants.DeploymentEnvironment;
import com.mdtl.appforge.runtime.dto.request.DeployRequest;
import com.mdtl.appforge.runtime.client.ApplicationClient;
import com.mdtl.appforge.runtime.client.DesignerClient;
import com.mdtl.appforge.runtime.dto.response.DeploymentResponse;
import com.mdtl.appforge.runtime.entity.DeploymentEntity;
import com.mdtl.appforge.runtime.exception.BusinessRuleException;
import com.mdtl.appforge.runtime.exception.ResourceNotFoundException;
import com.mdtl.appforge.runtime.mapper.RuntimeMapper;
import com.mdtl.appforge.runtime.repository.DeploymentRepository;
import com.mdtl.appforge.runtime.security.CurrentUser;
import com.mdtl.appforge.runtime.service.impl.DeploymentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeploymentServiceImplTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private DeploymentRepository repository;
    private ApplicationClient applicationClient;
    private DesignerClient designerClient;
    private DeploymentServiceImpl service;
    private final CollectionService collectionService = mock(CollectionService.class);

    @BeforeEach
    void setUp() {
        repository = mock(DeploymentRepository.class);
        applicationClient = mock(ApplicationClient.class);
        designerClient = mock(DesignerClient.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> {
            DeploymentEntity e = inv.getArgument(0);
            e.setId(10L);
            return e;
        });
        service = new DeploymentServiceImpl(repository, applicationClient, designerClient, new RuntimeMapper(json),
                currentUser, collectionService);
    }

    @Test
    void snapshotIncludesSiteCollectionsAndUsedForms() {
        when(applicationClient.getApplication("t1", 5L)).thenReturn(json.readTree(
                "{\"id\":5,\"slug\":\"crm\",\"status\":\"PUBLISHED\"}"));
        when(designerClient.listPages("t1", 5L)).thenReturn(json.readTree(
                "[{\"id\":1,\"layout\":{\"id\":\"r\",\"type\":\"container\",\"children\":[{\"id\":\"f\",\"type\":\"form\",\"props\":{\"formId\":\"12\"}}]}}]"));
        when(designerClient.getSite("t1", 5L)).thenReturn(json.readTree("{\"siteName\":\"CRM\"}"));
        when(designerClient.getForm("t1", 12L)).thenReturn(json.readTree("{\"id\":12,\"name\":\"Contact\"}"));
        when(collectionService.list("t1", 5L)).thenReturn(java.util.List.of(
                new com.mdtl.appforge.runtime.dto.response.CollectionResponse(1L, 5L, "posts", "Posts",
                        java.util.List.of(), new com.mdtl.appforge.runtime.dto.response.CollectionResponse.Permissions(
                        "ANYONE", "ADMIN"), null, null, null)));

        DeploymentResponse r = service.deploy("t1", 5L, null);

        assertThat(r.snapshot().path("site").path("siteName").asString()).isEqualTo("CRM");
        assertThat(r.snapshot().path("collections").get(0).path("key").asString()).isEqualTo("posts");
        assertThat(r.snapshot().path("forms").get(0).path("id").asInt()).isEqualTo(12);
    }

    @Test
    void deploySnapshotsPublishedAppAndPages() {
        when(applicationClient.getApplication("t1", 5L)).thenReturn(json.readTree(
                "{\"id\":5,\"slug\":\"crm\",\"name\":\"CRM\",\"status\":\"PUBLISHED\",\"currentVersion\":3}"));
        when(designerClient.listPages("t1", 5L)).thenReturn(json.readTree(
                "[{\"id\":1,\"name\":\"Home\",\"slug\":\"home\",\"isHome\":true}]"));
        when(repository.maxVersion("t1", 5L)).thenReturn(2);

        DeploymentResponse r = service.deploy("t1", 5L, null);

        assertThat(r.version()).isEqualTo(3);
        assertThat(r.appVersion()).isEqualTo(3);
        assertThat(r.appSlug()).isEqualTo("crm");
        assertThat(r.active()).isTrue();
        assertThat(r.deployedBy()).isEqualTo("u1");
        assertThat(r.snapshot().path("pages").get(0).path("slug").asString()).isEqualTo("home");
        assertThat(r.snapshot().path("application").path("name").asString()).isEqualTo("CRM");
        verify(repository).deactivateAll("t1", 5L);
        assertThat(r.environment()).isEqualTo(DeploymentEnvironment.DEVELOPMENT);
        assertThat(r.name()).isNull();
    }

    @Test
    void deployStoresNameEnvironmentAndNotes() {
        when(applicationClient.getApplication("t1", 5L)).thenReturn(json.readTree(
                "{\"id\":5,\"slug\":\"crm\",\"status\":\"PUBLISHED\",\"currentVersion\":1}"));
        when(designerClient.listPages("t1", 5L)).thenReturn(json.readTree("[]"));

        DeploymentResponse r = service.deploy("t1", 5L,
                new DeployRequest(" Release 1 ", DeploymentEnvironment.TEST, "smoke test"));

        assertThat(r.name()).isEqualTo("Release 1");
        assertThat(r.environment()).isEqualTo(DeploymentEnvironment.TEST);
        assertThat(r.notes()).isEqualTo("smoke test");
    }

    @Test
    void deployRejectsDraftApp() {
        when(applicationClient.getApplication("t1", 5L)).thenReturn(json.readTree(
                "{\"id\":5,\"slug\":\"crm\",\"status\":\"DRAFT\"}"));
        assertThatThrownBy(() -> service.deploy("t1", 5L, null)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void rollbackActivatesTargetAfterDeactivatingOthers() {
        DeploymentEntity old = new DeploymentEntity();
        old.setId(7L);
        old.setApplicationId(5L);
        old.setVersion(1);
        old.setSnapshot("{}");
        when(repository.findByIdAndTenantIdAndApplicationId(7L, "t1", 5L)).thenReturn(Optional.of(old));

        DeploymentResponse r = service.rollback("t1", 5L, 7L);

        assertThat(r.active()).isTrue();
        assertThat(r.version()).isEqualTo(1);
        verify(repository).deactivateAll("t1", 5L);
    }

    @Test
    void bySlugWithoutActiveDeploymentIsNotFound() {
        when(repository.findFirstByTenantIdAndAppSlugAndActiveTrueOrderByVersionDesc("t1", "crm"))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getActiveBySlug("t1", "crm"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
