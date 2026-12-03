package com.mdtl.appforge.designer.constants;

import java.util.List;
import java.util.Set;

/** Form.io-like component types accepted in a form schema. */
public final class FormComponentTypes {

    public static final List<String> ALL = List.of(
            "textfield", "number", "email", "password", "textarea", "select", "radio", "checkbox",
            "datetime", "file", "datagrid", "panel", "tabs", "columns", "button");

    /** Types that only group other components and hold no value of their own. */
    public static final Set<String> LAYOUT = Set.of("panel", "tabs", "columns");

    /** Types that never produce a submission value. */
    public static final Set<String> NON_INPUT = Set.of("panel", "tabs", "columns", "button");

    public static final Set<String> ALLOWED = Set.copyOf(ALL);

    private FormComponentTypes() {
    }
}
