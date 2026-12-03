package com.mdtl.appforge.application.mapper;

import com.mdtl.appforge.application.dto.response.CollaboratorResponse;
import com.mdtl.appforge.application.dto.response.CommentResponse;
import com.mdtl.appforge.application.entity.ApplicationCollaboratorEntity;
import com.mdtl.appforge.application.entity.ApplicationCommentEntity;
import org.springframework.stereotype.Component;

@Component
public class CollaborationMapper {

    public CommentResponse toResponse(ApplicationCommentEntity e) {
        return new CommentResponse(e.getId(), e.getApplicationId(), e.getAuthorId(), e.getAuthorName(), e.getText(),
                e.getCreatedAt());
    }

    public CollaboratorResponse toResponse(ApplicationCollaboratorEntity e) {
        return new CollaboratorResponse(e.getId(), e.getApplicationId(), e.getUserId(), e.getDisplayName(),
                e.getRole(), e.getCreatedAt());
    }
}
