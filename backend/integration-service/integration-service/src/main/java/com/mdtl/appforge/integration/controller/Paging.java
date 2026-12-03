package com.mdtl.appforge.integration.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

final class Paging {

    private Paging() {
    }

    /** Newest first, page size clamped to 1..100. */
    static PageRequest newestFirst(int page, int size, String createdField) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, createdField).and(Sort.by(Sort.Direction.DESC, "id")));
    }
}
