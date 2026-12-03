package com.mdtl.appforge.designer.service;

import com.mdtl.appforge.designer.client.ApplicationServiceClient;
import com.mdtl.appforge.designer.constants.FormDisplay;
import com.mdtl.appforge.designer.dto.request.CreateFormRequest;
import com.mdtl.appforge.designer.dto.request.UpdateFormRequest;
import com.mdtl.appforge.designer.dto.response.FormResponse;
import com.mdtl.appforge.designer.dto.response.SubmissionValidationResponse;
import com.mdtl.appforge.designer.entity.FormEntity;
import com.mdtl.appforge.designer.exception.InvalidDesignException;
import com.mdtl.appforge.designer.mapper.DesignerMapper;
import com.mdtl.appforge.designer.repository.FormRepository;
import com.mdtl.appforge.designer.security.CurrentUser;
import com.mdtl.appforge.designer.service.impl.ApplicationGuard;
import com.mdtl.appforge.designer.service.impl.FormServiceImpl;
import com.mdtl.appforge.designer.validation.FormSchemaValidator;
import com.mdtl.appforge.designer.validation.SubmissionValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FormServiceImplTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private FormRepository repository;
    private FormServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(FormRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new FormServiceImpl(repository, new DesignerMapper(json), new FormSchemaValidator(json),
                new SubmissionValidator(), currentUser,
                new ApplicationGuard(mock(ApplicationServiceClient.class), false));
    }

    @Test
    void createStoresValidatedSchemaWithDefaultDisplay() {
        FormResponse r = service.create("t1", new CreateFormRequest(3L, " Leave ", null,
                json.readTree("{\"components\":[{\"type\":\"textfield\",\"key\":\"name\"}]}")));
        assertThat(r.name()).isEqualTo("Leave");
        assertThat(r.display()).isEqualTo(FormDisplay.FORM);
        assertThat(r.schema().get("components").get(0).get("key").asString()).isEqualTo("name");
        assertThat(r.createdBy()).isEqualTo("u1");
    }

    @Test
    void createRejectsInvalidSchema() {
        assertThatThrownBy(() -> service.create("t1", new CreateFormRequest(3L, "Leave", FormDisplay.WIZARD,
                json.readTree("{\"components\":[{\"type\":\"textfield\"}]}"))))
                .isInstanceOf(InvalidDesignException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void updateChangesSchemaAndDisplay() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(entity()));
        FormResponse r = service.update("t1", 1L, new UpdateFormRequest("Leave v2", FormDisplay.WIZARD,
                json.readTree("{\"components\":[{\"type\":\"number\",\"key\":\"days\"}]}")));
        assertThat(r.display()).isEqualTo(FormDisplay.WIZARD);
        assertThat(r.schema().get("components").get(0).get("type").asString()).isEqualTo("number");
    }

    @Test
    void validateSubmissionUsesStoredSchema() {
        when(repository.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(entity()));
        SubmissionValidationResponse r = service.validateSubmission("t1", 1L, json.readTree("{\"data\":{}}"));
        assertThat(r.valid()).isFalse();
        assertThat(r.errors().get(0).field()).isEqualTo("name");
    }

    private static FormEntity entity() {
        FormEntity e = new FormEntity();
        e.setId(1L);
        e.setTenantId("t1");
        e.setApplicationId(3L);
        e.setName("Leave");
        e.setSchemaJson("{\"components\":[{\"type\":\"textfield\",\"key\":\"name\",\"validate\":{\"required\":true}}]}");
        return e;
    }
}
