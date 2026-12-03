package com.mdtl.appforge.application.service;

import com.mdtl.appforge.application.dto.response.CommentResponse;

import java.util.List;

public interface CommentService {

    List<CommentResponse> list(String tenantId, Long applicationId);

    CommentResponse add(String tenantId, Long applicationId, String text);

    void delete(String tenantId, Long applicationId, Long commentId);
}
