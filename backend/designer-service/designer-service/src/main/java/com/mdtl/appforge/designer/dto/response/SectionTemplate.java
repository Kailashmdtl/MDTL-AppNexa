package com.mdtl.appforge.designer.dto.response;

import java.util.Map;

/** Ready-made page section: a layout node tree {id,type,props,styles,events,children}. */
public record SectionTemplate(String key, String name, String category, String description,
                              Map<String, Object> layout) {
}
