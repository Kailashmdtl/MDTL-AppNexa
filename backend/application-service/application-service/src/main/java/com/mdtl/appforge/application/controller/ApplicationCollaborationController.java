package com.mdtl.appforge.application.controller;

import com.mdtl.appforge.application.constants.ApiPaths;
import com.mdtl.appforge.application.dto.request.AddCollaboratorRequest;
import com.mdtl.appforge.application.dto.request.CreateCommentRequest;
import com.mdtl.appforge.application.dto.response.CollaboratorResponse;
import com.mdtl.appforge.application.dto.response.CommentResponse;
import com.mdtl.appforge.application.service.CollaboratorService;
import com.mdtl.appforge.application.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Comments and collaborators of one application. */
@RestController
@RequestMapping(ApiPaths.APPLICATIONS + "/{id}")
@Tag(name = "Application collaboration")
public class ApplicationCollaborationController {

    private final CommentService comments;
    private final CollaboratorService collaborators;

    public ApplicationCollaborationController(CommentService comments, CollaboratorService collaborators) {
        this.comments = comments;
        this.collaborators = collaborators;
    }

    @GetMapping("/comments")
    @Operation(summary = "List comments (oldest first)")
    public List<CommentResponse> listComments(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return comments.list(tenantId, id);
    }

    @PostMapping("/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a comment as the current user")
    public CommentResponse addComment(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody CreateCommentRequest request) {
        return comments.add(tenantId, id, request.text());
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a comment (author or ADMIN only)")
    public void deleteComment(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @PathVariable Long commentId) {
        comments.delete(tenantId, id, commentId);
    }

    @GetMapping("/collaborators")
    @Operation(summary = "List collaborators")
    public List<CollaboratorResponse> listCollaborators(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id) {
        return collaborators.list(tenantId, id);
    }

    @PostMapping("/collaborators")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a collaborator (role OWNER, EDITOR or VIEWER)")
    public CollaboratorResponse addCollaborator(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @Valid @RequestBody AddCollaboratorRequest request) {
        return collaborators.add(tenantId, id, request);
    }

    @DeleteMapping("/collaborators/{collabId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a collaborator")
    public void deleteCollaborator(
            @RequestHeader(value = ApiPaths.TENANT_HEADER, defaultValue = ApiPaths.DEFAULT_TENANT) String tenantId,
            @PathVariable Long id, @PathVariable Long collabId) {
        collaborators.delete(tenantId, id, collabId);
    }
}
