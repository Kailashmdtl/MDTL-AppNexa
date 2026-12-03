package com.mdtl.appforge.application.controller;

import com.mdtl.appforge.application.constants.CollaboratorRole;
import com.mdtl.appforge.application.dto.request.AddCollaboratorRequest;
import com.mdtl.appforge.application.dto.response.CollaboratorResponse;
import com.mdtl.appforge.application.dto.response.CommentResponse;
import com.mdtl.appforge.application.exception.ForbiddenOperationException;
import com.mdtl.appforge.application.exception.GlobalExceptionHandler;
import com.mdtl.appforge.application.service.CollaboratorService;
import com.mdtl.appforge.application.service.CommentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationCollaborationControllerTest {

    private CommentService comments;
    private CollaboratorService collaborators;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        comments = mock(CommentService.class);
        collaborators = mock(CollaboratorService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new ApplicationCollaborationController(comments, collaborators))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void listAndAddComments() throws Exception {
        CommentResponse c = new CommentResponse(3L, 1L, "u1", "alice", "Hi", Instant.now());
        when(comments.list("default", 1L)).thenReturn(List.of(c));
        when(comments.add("default", 1L, "Hi")).thenReturn(c);

        mvc.perform(get("/api/v1/applications/1/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].authorName").value("alice"))
                .andExpect(jsonPath("$[0].text").value("Hi"));
        mvc.perform(post("/api/v1/applications/1/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Hi\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3));
    }

    @Test
    void blankCommentIs400() throws Exception {
        mvc.perform(post("/api/v1/applications/1/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.text").exists());
    }

    @Test
    void deleteCommentByOtherUserIs403() throws Exception {
        doThrow(new ForbiddenOperationException("no")).when(comments).delete("default", 1L, 3L);
        mvc.perform(delete("/api/v1/applications/1/comments/3")).andExpect(status().isForbidden());
    }

    @Test
    void addListDeleteCollaborators() throws Exception {
        CollaboratorResponse r = new CollaboratorResponse(4L, 1L, "bob", "Bob", CollaboratorRole.EDITOR, Instant.now());
        when(collaborators.add(eq("default"), eq(1L), eq(new AddCollaboratorRequest("bob", "Bob",
                CollaboratorRole.EDITOR)))).thenReturn(r);
        when(collaborators.list("default", 1L)).thenReturn(List.of(r));

        mvc.perform(post("/api/v1/applications/1/collaborators").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"bob\",\"displayName\":\"Bob\",\"role\":\"EDITOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("EDITOR"));
        mvc.perform(get("/api/v1/applications/1/collaborators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value("bob"));
        mvc.perform(delete("/api/v1/applications/1/collaborators/4")).andExpect(status().isNoContent());
        verify(collaborators).delete("default", 1L, 4L);
    }

    @Test
    void invalidRoleIs400() throws Exception {
        mvc.perform(post("/api/v1/applications/1/collaborators").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"bob\",\"role\":\"GOD\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/applications/1/collaborators").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"bob\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.role").exists());
    }
}
