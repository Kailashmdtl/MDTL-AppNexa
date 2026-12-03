package com.mdtl.appforge.application.service.impl;

import com.mdtl.appforge.application.dto.response.CommentResponse;
import com.mdtl.appforge.application.entity.ApplicationCommentEntity;
import com.mdtl.appforge.application.exception.ForbiddenOperationException;
import com.mdtl.appforge.application.exception.ResourceNotFoundException;
import com.mdtl.appforge.application.mapper.CollaborationMapper;
import com.mdtl.appforge.application.repository.ApplicationCommentRepository;
import com.mdtl.appforge.application.repository.ApplicationRepository;
import com.mdtl.appforge.application.security.CurrentUser;
import com.mdtl.appforge.application.service.CommentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CommentServiceImpl implements CommentService {

    private final ApplicationRepository applications;
    private final ApplicationCommentRepository comments;
    private final CollaborationMapper mapper;
    private final CurrentUser currentUser;

    public CommentServiceImpl(ApplicationRepository applications, ApplicationCommentRepository comments,
                              CollaborationMapper mapper, CurrentUser currentUser) {
        this.applications = applications;
        this.comments = comments;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentResponse> list(String tenantId, Long applicationId) {
        requireApplication(tenantId, applicationId);
        return comments.findByTenantIdAndApplicationIdOrderByCreatedAtAscIdAsc(tenantId, applicationId).stream()
                .map(mapper::toResponse).toList();
    }

    @Override
    public CommentResponse add(String tenantId, Long applicationId, String text) {
        requireApplication(tenantId, applicationId);
        ApplicationCommentEntity e = new ApplicationCommentEntity();
        e.setTenantId(tenantId);
        e.setApplicationId(applicationId);
        e.setAuthorId(currentUser.id());
        e.setAuthorName(currentUser.displayName());
        e.setText(text.trim());
        return mapper.toResponse(comments.save(e));
    }

    @Override
    public void delete(String tenantId, Long applicationId, Long commentId) {
        ApplicationCommentEntity e = comments.findByIdAndTenantIdAndApplicationId(commentId, tenantId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", commentId));
        if (!e.getAuthorId().equals(currentUser.id()) && !currentUser.isAdmin()) {
            throw new ForbiddenOperationException("Only the author or an ADMIN can delete this comment");
        }
        comments.delete(e);
    }

    private void requireApplication(String tenantId, Long applicationId) {
        if (applications.findByIdAndTenantId(applicationId, tenantId).isEmpty()) {
            throw new ResourceNotFoundException("Application", applicationId);
        }
    }
}
