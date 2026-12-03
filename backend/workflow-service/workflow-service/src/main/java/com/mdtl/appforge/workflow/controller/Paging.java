package com.mdtl.appforge.workflow.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Set;

/** Builds a safe PageRequest (size 1..100, whitelisted sort field, id as tie-breaker). */
final class Paging {

    private Paging() {
    }

    static PageRequest of(int page, int size, String sort, String direction, Set<String> sortable, String fallback) {
        String field = sortable.contains(sort) ? sort : fallback;
        Sort.Direction dir = "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(dir, field).and(Sort.by(Sort.Direction.DESC, "id")));
    }
}
