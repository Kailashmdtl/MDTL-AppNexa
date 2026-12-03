package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.dto.request.CustomComponentRequest;
import com.mdtl.appforge.designer.dto.response.CustomComponentResponse;
import com.mdtl.appforge.designer.entity.CustomComponentEntity;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.exception.ResourceNotFoundException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.CustomComponentRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.impl.CustomComponentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CustomComponentServiceImplTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private CustomComponentRepository repository;
    private CustomComponentServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(CustomComponentRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new CustomComponentServiceImpl(repository, new DesignerMapper(json), currentUser);
    }

    @Test
    void createStoresDefinitionAsJson() {
        CustomComponentResponse r = service.create("t1", new CustomComponentRequest(" Header ", "section",
                json.readTree("{\"type\":\"container\",\"children\":[]}")));
        assertThat(r.name()).isEqualTo("Header");
        assertThat(r.type()).isEqualTo("section");
        assertThat(r.createdBy()).isEqualTo("u1");
        assertThat(r.definition().get("type").asString()).isEqualTo("container");
    }

    @Test
    void scalarDefinitionIsRejected() {
        assertThatThrownBy(() -> service.create("t1",
                new CustomComponentRequest("X", "widget", json.readTree("42"))))
                .isInstanceOf(InvalidDesignException.class);
    }

    @Test
    void updateChangesFieldsAndMissingIs404() {
        CustomComponentEntity e = new CustomComponentEntity();
        e.setTenantId("t1");
        e.setName("Old");
        e.setType("widget");
        e.setDefinition("{}");
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));

        CustomComponentResponse r = service.update("t1", 1L,
                new CustomComponentRequest("New", "section", json.readTree("[1,2]")));
        assertThat(r.name()).isEqualTo("New");
        assertThat(r.definition().isArray()).isTrue();

        when(repository.findByIdAndTenantId(2L, "t1")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("t1", 2L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete("t1", 2L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesEntity() {
        CustomComponentEntity e = new CustomComponentEntity();
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(e));
        service.delete("t1", 1L);
        verify(repository).delete(e);
    }
}
