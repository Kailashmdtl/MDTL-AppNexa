package com.mdtl.appforge.runtime.constants;

import com.mdtl.appforge.runtime.dto.response.CollectionResponse;

import java.util.Map;

/** Blog (Phase W2) on top of CMS collections: collection keys and the public visibility rule. */
public final class BlogConstants {

    public static final String POSTS = "posts";
    public static final String CATEGORIES = "categories";
    public static final String COMMENTS = "comments";
    public static final String STATUS_PUBLISHED = "published";
    public static final int RSS_ITEMS = 20;
    public static final int COMMENT_MAX_LENGTH = 2000;

    /**
     * Server-side public filter: posts only with status=published, comments only with approved=true.
     * Applies when the collection is the blog one (key posts/comments that has the status/approved field).
     */
    public record Visibility(String field) {
        public boolean matches(Map<String, Object> data) {
            Object v = data == null ? null : data.get(field);
            if ("approved".equals(field)) {
                return Boolean.TRUE.equals(v);
            }
            return v instanceof String s && STATUS_PUBLISHED.equalsIgnoreCase(s.trim());
        }
    }

    /** The visibility filter for a collection, or null when public reads are not restricted. */
    public static Visibility visibility(CollectionResponse c) {
        if (c == null || c.fields() == null) {
            return null;
        }
        String field = switch (c.key()) {
            case POSTS -> "status";
            case COMMENTS -> "approved";
            default -> null;
        };
        if (field == null || c.fields().stream().noneMatch(f -> field.equals(f.key()))) {
            return null;
        }
        return new Visibility(field);
    }

    private BlogConstants() {
    }
}
