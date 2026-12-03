package com.mdtl.appforge.template.service;

import com.mdtl.appforge.template.constants.TemplateCategory;
import com.mdtl.appforge.template.dto.request.TemplateRequest;
import com.mdtl.appforge.template.dto.response.InstantiatedTemplateResponse;
import com.mdtl.appforge.template.entity.TemplateEntity;
import com.mdtl.appforge.template.exception.BusinessRuleException;
import com.mdtl.appforge.template.exception.DuplicateResourceException;
import com.mdtl.appforge.template.mapper.JsonSupport;
import com.mdtl.appforge.template.mapper.TemplateMapper;
import com.mdtl.appforge.template.repository.TemplateRepository;
import com.mdtl.appforge.template.security.CurrentUser;
import com.mdtl.appforge.template.service.impl.TemplateServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TemplateServiceImplTest {

    private TemplateRepository repository;
    private TemplateServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(TemplateRepository.class);
        CurrentUser currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new TemplateServiceImpl(repository, new TemplateMapper(), currentUser);
    }

    @Test
    void createStoresJsonAndTags() {
        var r = service.create("t1", new TemplateRequest(TemplateCategory.PAGE, " My Page ", null, null,
                JsonSupport.readTree("{\"title\":\"{{title}}\"}"), List.of("CRUD", "crud", "List")));
        assertThat(r.name()).isEqualTo("My Page");
        assertThat(r.tags()).containsExactly("crud", "list");
        assertThat(r.placeholders()).containsExactly("title");
        assertThat(r.builtIn()).isFalse();
        assertThat(r.createdBy()).isEqualTo("u1");
    }

    @Test
    void duplicateNameIsRejected() {
        when(repository.existsByTenantIdAndName("t1", "X")).thenReturn(true);
        assertThatThrownBy(() -> service.create("t1", new TemplateRequest(TemplateCategory.FORM, "X", null, null,
                JsonSupport.readTree("{}"), null))).isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void instantiateReplacesAndEscapesPlaceholders() {
        TemplateEntity e = template("{\"title\":\"{{title}}\",\"api\":\"{{ apiPath }}\",\"x\":\"{{missing}}\"}", true);
        when(repository.findVisible(1L, "t1")).thenReturn(Optional.of(e));

        InstantiatedTemplateResponse r = service.instantiate("t1", 1L,
                Map.of("title", "Say \"hi\"", "apiPath", "/api/v1/employees"));

        assertThat(r.content().get("title").asString()).isEqualTo("Say \"hi\"");
        assertThat(r.content().get("api").asString()).isEqualTo("/api/v1/employees");
        assertThat(r.unresolved()).containsExactly("missing");
    }

    @Test
    void builtInTemplatesAreReadOnly() {
        when(repository.findVisible(1L, "t1")).thenReturn(Optional.of(template("{}", true)));
        assertThatThrownBy(() -> service.delete("t1", 1L)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).delete(any());
    }

    private static TemplateEntity template(String content, boolean builtIn) {
        TemplateEntity e = new TemplateEntity();
        e.setId(1L);
        e.setTenantId("global");
        e.setName("T");
        e.setCategory(TemplateCategory.PAGE);
        e.setContent(content);
        e.setBuiltIn(builtIn);
        return e;
    }
}
