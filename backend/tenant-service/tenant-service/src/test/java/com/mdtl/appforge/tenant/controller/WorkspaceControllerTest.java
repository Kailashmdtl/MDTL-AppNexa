package com.mdtl.appforge.tenant.controller;

import com.mdtl.appforge.tenant.constants.MemberRole;
import com.mdtl.appforge.tenant.dto.response.MemberResponse;
import com.mdtl.appforge.tenant.dto.response.WorkspaceResponse;
import com.mdtl.appforge.tenant.exception.GlobalExceptionHandler;
import com.mdtl.appforge.tenant.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WorkspaceControllerTest {

    private WorkspaceService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(WorkspaceService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new WorkspaceController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createUsesTenantHeader() throws Exception {
        when(service.create(eq("t1"), any())).thenReturn(
                new WorkspaceResponse(3L, "t1", "Sales", "sales", null, "u1", null, null, null));
        mvc.perform(post("/api/v1/workspaces").header("X-Tenant-Id", "t1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Sales\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/workspaces/3"))
                .andExpect(jsonPath("$.tenantId").value("t1"));
    }

    @Test
    void addMemberWithBadRoleIs400() throws Exception {
        mvc.perform(post("/api/v1/workspaces/3/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"u2\",\"role\":\"OWNER\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembersDefaultsTenant() throws Exception {
        when(service.listMembers("default", 3L)).thenReturn(
                List.of(new MemberResponse(1L, 3L, "u1", MemberRole.ADMIN, "u1", null, null)));
        mvc.perform(get("/api/v1/workspaces/3/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("ADMIN"));
    }

    @Test
    void changeRoleAndRemove() throws Exception {
        when(service.changeRole("default", 3L, "u2", MemberRole.DEVELOPER)).thenReturn(
                new MemberResponse(2L, 3L, "u2", MemberRole.DEVELOPER, "u1", null, null));
        mvc.perform(patch("/api/v1/workspaces/3/members/u2").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DEVELOPER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DEVELOPER"));
        mvc.perform(delete("/api/v1/workspaces/3/members/u2")).andExpect(status().isNoContent());
        verify(service).removeMember("default", 3L, "u2");
    }
}
