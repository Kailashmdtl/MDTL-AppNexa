package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.dto.request.EntityModelRequest;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.response.EntityModelResponse;
import com.mdtl.appforge.template.exception.DuplicateResourceException;
import com.mdtl.appforge.template.exception.InvalidModelException;
import com.mdtl.appforge.template.mapper.EntityModelMapper;
import com.mdtl.appforge.template.repository.EntityModelRepository;
import com.mdtl.appforge.template.security.CurrentUser;
import com.mdtl.appforge.template.service.impl.EntityModelServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EntityModelServiceImplTest {

    private EntityModelRepository repository;
    private EntityModelServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(EntityModelRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new EntityModelServiceImpl(repository, new EntityModelMapper(), currentUser);
    }

    @Test
    void createDefaultsTableNameAndRoundTripsFields() {
        EntityModelResponse r = service.create("t1", new EntityModelRequest(3L, "LeaveRequest", null, null,
                List.of(FieldDefinition.of("reason", FieldType.TEXT).withRequired(true)), null));
        assertThat(r.tableName()).isEqualTo("leave_request");
        assertThat(r.fields()).hasSize(1);
        assertThat(r.fields().get(0).required()).isTrue();
        assertThat(r.applicationId()).isEqualTo(3L);
    }

    @Test
    void invalidNameIsRejected() {
        assertThatThrownBy(() -> service.create("t1", new EntityModelRequest(3L, "Table", null, null, null, null)))
                .isInstanceOf(InvalidModelException.class).hasMessageContaining("reserved");
    }

    @Test
    void duplicateNameInApplicationIsRejected() {
        when(repository.existsByTenantIdAndApplicationIdAndNameIgnoreCase("t1", 3L, "Employee")).thenReturn(true);
        assertThatThrownBy(() -> service.create("t1", new EntityModelRequest(3L, "Employee", null, null, null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void importJdlCreatesAllEntitiesOrNone() {
        List<EntityModelResponse> created = service.importJdl("t1", 3L, """
                entity Employee { name String required }
                entity Department { name String }
                relationship ManyToOne { Employee{department} to Department }
                """);
        assertThat(created).extracting(EntityModelResponse::name).containsExactly("Employee", "Department");
        verify(repository, times(2)).save(any());

        assertThatThrownBy(() -> service.importJdl("t1", 3L, "entity Select { from String }"))
                .isInstanceOf(InvalidModelException.class);
        verify(repository, times(2)).save(any());
    }
}
