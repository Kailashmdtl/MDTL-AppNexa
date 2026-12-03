package com.mdtl.appforge.application.dto.response;

import java.time.Instant;

public record CommentResponse(Long id, Long applicationId, String authorId, String authorName, String text,
                              Instant createdAt) {
}
