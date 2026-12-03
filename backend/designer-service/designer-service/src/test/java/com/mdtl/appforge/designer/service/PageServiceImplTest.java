package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.client.ApplicationServiceClient;
import com.mdtl.appforge.designer.dto.request.CreatePageRequest;
import com.mdtl.appforge.designer.dto.request.UpdatePageRequest;
import com.mdtl.appforge.designer.dto.response.DesignPageResponse;
import com.mdtl.appforge.designer.entity.PageEntity;
import com.mdtl.appforge.designer.entity.PageVersionEntity;
import com.mdtl.appforge.designer.exception.BusinessRuleException;
import com.mdtl.appforge.designer.exception.DuplicateResourceException;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.PageRepository;
import com.mdtl.appforge.designer.repository.PageVersionRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.impl.ApplicationGuard;
import com.mdtl.appforge.designer.service.impl.PageHtmlExporter;
import com.mdtl.appforge.designer.service.impl.PageServiceImpl;
import com.mdtl.appforge.designer.validation.LayoutValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PageServiceImplTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private PageRepository repository;
    private PageVersionRepository versionRepository;
    private ApplicationServiceClient appClient;
    private PageServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(PageRepository.class);
        versionRepository = mock(PageVersionRepository.class);
        appClient = mock(ApplicationServiceClient.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> {
            PageEntity e = inv.getArgument(0);
            if (e.getId() == null) {
                e.setId(10L);
            }
            return e;
        });
        service = build(false, currentUser);
    }

    private PageServiceImpl build(boolean validateApp, CurrentUser currentUser) {
        return new PageServiceImpl(repository, versionRepository, new DesignerMapper(json), new LayoutValidator(),
                new PageHtmlExporter(), currentUser, new ApplicationGuard(appClient, validateApp));
    }

    @Test
    void createGeneratesSlugRouteDefaultLayoutAndVersion1() {
        when(repository.existsByTenantIdAndApplicationIdAndSlug("t1", 5L, "home")).thenReturn(true);

        DesignPageResponse r = service.create("t1",
                new CreatePageRequest(5L, "Home", null, null, null, true, null, null, null, null, null, null, null));

        assertThat(r.slug()).isEqualTo("home-2");
        assertThat(r.routePath()).isEqualTo("/home-2");
        assertThat(r.currentVersion()).isEqualTo(1);
        assertThat(r.layout().get("type").asString()).isEqualTo("container");
        ArgumentCaptor<PageVersionEntity> v = ArgumentCaptor.forClass(PageVersionEntity.class);
        verify(versionRepository).save(v.capture());
        assertThat(v.getValue().getVersionNumber()).isEqualTo(1);
        assertThat(v.getValue().getCreatedBy()).isEqualTo("u1");
        verify(repository).clearHome("t1", 5L, 10L);
    }

    @Test
    void createRejectsDuplicateSlug() {
        when(repository.existsByTenantIdAndApplicationIdAndSlug("t1", 5L, "home")).thenReturn(true);
        assertThatThrownBy(() -> service.create("t1",
                new CreatePageRequest(5L, "Home", "home", null, null, null, null, null, null, null, null, null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void createRejectsInvalidLayout() {
        assertThatThrownBy(() -> service.create("t1", new CreatePageRequest(5L, "Home", null, null, null, null,
                json.readTree("{\"children\":[]}"), null, null, null, null, null, null)))
                .isInstanceOf(InvalidDesignException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void createChecksApplicationWhenEnabled() {
        CurrentUser cu = mock(CurrentUser.class);
        when(appClient.applicationExists("t1", 5L)).thenReturn(false);
        PageServiceImpl strict = build(true, cu);
        assertThatThrownBy(() -> strict.create("t1",
                new CreatePageRequest(5L, "Home", null, null, null, null, null, null, null, null, null, null, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateIncrementsVersionAndSnapshots() {
        PageEntity e = entity();
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));

        DesignPageResponse r = service.update("t1", 1L, new UpdatePageRequest("Main", null, "/main", 2, null,
                json.readTree("{\"id\":\"root\",\"type\":\"container\",\"children\":[{\"type\":\"text\"}]}"),
                "p{}", null, "added text", null, null, null, null));

        assertThat(r.currentVersion()).isEqualTo(2);
        assertThat(r.layout().get("children").size()).isEqualTo(1);
        assertThat(r.routePath()).isEqualTo("/main");
        ArgumentCaptor<PageVersionEntity> v = ArgumentCaptor.forClass(PageVersionEntity.class);
        verify(versionRepository).save(v.capture());
        assertThat(v.getValue().getVersionNumber()).isEqualTo(2);
        assertThat(v.getValue().getComment()).isEqualTo("added text");
    }

    @Test
    void restoreCopiesSnapshotAsNewVersion() {
        PageEntity e = entity();
        e.setCurrentVersion(3);
        PageVersionEntity old = new PageVersionEntity();
        old.setPageId(1L);
        old.setVersionNumber(1);
        old.setLayoutJson("{\"type\":\"container\",\"id\":\"old\"}");
        old.setStyles(".old{}");
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));
        when(versionRepository.findByPageIdAndVersionNumber(1L, 1)).thenReturn(Optional.of(old));

        DesignPageResponse r = service.restore("t1", 1L, 1);

        assertThat(r.currentVersion()).isEqualTo(4);
        assertThat(r.layout().get("id").asString()).isEqualTo("old");
        assertThat(r.styles()).isEqualTo(".old{}");
    }

    @Test
    void restoreMissingVersionIs404() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(entity()));
        when(versionRepository.findByPageIdAndVersionNumber(1L, 9)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.restore("t1", 1L, 9)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void exportRendersStoredLayout() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(entity()));
        assertThat(service.export("t1", 1L).html()).isEqualTo("<div id=\"root\" class=\"af-container\"></div>");
    }

    @Test
    void otherTenantSeesNotFound() {
        when(repository.findByIdAndTenantId(1L, "t2")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("t2", 1L)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static PageEntity entity() {
        PageEntity e = new PageEntity();
        e.setId(1L);
        e.setTenantId("t1");
        e.setApplicationId(5L);
        e.setName("Home");
        e.setSlug("home");
        e.setRoutePath("/home");
        e.setLayoutJson("{\"id\":\"root\",\"type\":\"container\",\"children\":[]}");
        e.setCurrentVersion(1);
        return e;
    }
}
