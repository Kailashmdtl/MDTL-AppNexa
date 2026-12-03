package com.mdtl.appforge.application.service;

import com.mdtl.appforge.application.constants.CollaboratorRole;
import com.mdtl.appforge.application.dto.request.AddCollaboratorRequest;
import com.mdtl.appforge.application.dto.response.CollaboratorResponse;
import com.mdtl.appforge.application.dto.response.CommentResponse;
import com.mdtl.appforge.application.entity.ApplicationCommentEntity;
import com.mdtl.appforge.application.entity.ApplicationEntity;
import com.mdtl.appforge.application.exception.DuplicateResourceException;
import com.mdtl.appforge.application.exception.ForbiddenOperationException;
import com.mdtl.appforge.application.exception.ResourceNotFoundException;
import com.mdtl.appforge.application.mapper.CollaborationMapper;
import com.mdtl.appforge.application.repository.ApplicationCollaboratorRepository;
import com.mdtl.appforge.application.repository.ApplicationCommentRepository;
import com.mdtl.appforge.application.repository.ApplicationRepository;
import com.mdtl.appforge.application.security.CurrentUser;
import com.mdtl.appforge.application.service.impl.CollaboratorServiceImpl;
import com.mdtl.appforge.application.service.impl.CommentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CollaborationServiceImplTest {

    private ApplicationRepository applications;
    private ApplicationCommentRepository comments;
    private ApplicationCollaboratorRepository collaborators;
    private CurrentUser currentUser;
    private CommentServiceImpl commentService;
    private CollaboratorServiceImpl collaboratorService;

    @BeforeEach
    void setUp() {
        applications = mock(ApplicationRepository.class);
        comments = mock(ApplicationCommentRepository.class);
        collaborators = mock(ApplicationCollaboratorRepository.class);
        currentUser = mock(CurrentUser.class);
        when(currentUser.id()).thenReturn("u1");
        when(currentUser.displayName()).thenReturn("alice");
        when(applications.findByIdAndTenantId(1L, "t1")).thenReturn(Optional.of(new ApplicationEntity()));
        when(comments.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(collaborators.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CollaborationMapper mapper = new CollaborationMapper();
        commentService = new CommentServiceImpl(applications, comments, mapper, currentUser);
        collaboratorService = new CollaboratorServiceImpl(applications, collaborators, mapper);
    }

    @Test
    void addCommentUsesCurrentUserAsAuthor() {
        CommentResponse r = commentService.add("t1", 1L, "  Looks good  ");
        assertThat(r.authorId()).isEqualTo("u1");
        assertThat(r.authorName()).isEqualTo("alice");
        assertThat(r.text()).isEqualTo("Looks good");
        assertThat(r.applicationId()).isEqualTo(1L);
    }

    @Test
    void commentOnUnknownApplicationIs404() {
        when(applications.findByIdAndTenantId(2L, "t1")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> commentService.add("t1", 2L, "x")).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> commentService.list("t1", 2L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void onlyAuthorOrAdminCanDeleteComment() {
        ApplicationCommentEntity c = new ApplicationCommentEntity();
        c.setAuthorId("someone-else");
        when(comments.findByIdAndTenantIdAndApplicationId(5L, "t1", 1L)).thenReturn(Optional.of(c));

        when(currentUser.isAdmin()).thenReturn(false);
        assertThatThrownBy(() -> commentService.delete("t1", 1L, 5L))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(comments, never()).delete(any());

        when(currentUser.isAdmin()).thenReturn(true);
        commentService.delete("t1", 1L, 5L);
        verify(comments).delete(c);
    }

    @Test
    void authorCanDeleteOwnComment() {
        ApplicationCommentEntity c = new ApplicationCommentEntity();
        c.setAuthorId("u1");
        when(comments.findByIdAndTenantIdAndApplicationId(5L, "t1", 1L)).thenReturn(Optional.of(c));
        commentService.delete("t1", 1L, 5L);
        verify(comments).delete(c);
    }

    @Test
    void addCollaboratorDefaultsDisplayNameAndRejectsDuplicate() {
        CollaboratorResponse r = collaboratorService.add("t1", 1L,
                new AddCollaboratorRequest("bob", null, CollaboratorRole.EDITOR));
        assertThat(r.displayName()).isEqualTo("bob");
        assertThat(r.role()).isEqualTo(CollaboratorRole.EDITOR);

        when(collaborators.existsByApplicationIdAndUserId(1L, "bob")).thenReturn(true);
        assertThatThrownBy(() -> collaboratorService.add("t1", 1L,
                new AddCollaboratorRequest("bob", "Bob", CollaboratorRole.VIEWER)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void deleteUnknownCollaboratorIs404() {
        when(collaborators.findByIdAndTenantIdAndApplicationId(9L, "t1", 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> collaboratorService.delete("t1", 1L, 9L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
