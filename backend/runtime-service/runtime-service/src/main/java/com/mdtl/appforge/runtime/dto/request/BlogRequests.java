package com.mdtl.appforge.runtime.dto.request;

import com.mdtl.appforge.runtime.constants.BlogConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Blog request bodies. */
public final class BlogRequests {

    /** Public comment by a site member; authorName comes from the member, approved is always false. */
    public record CommentCreate(@NotBlank @Size(max = BlogConstants.COMMENT_MAX_LENGTH) String body) {
    }

    /** Admin moderation. */
    public record Moderation(@NotNull Boolean approved) {
    }

    private BlogRequests() {
    }
}
