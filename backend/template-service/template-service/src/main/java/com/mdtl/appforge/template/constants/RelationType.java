package com.mdtl.appforge.template.constants;

public enum RelationType {
    ONE_TO_ONE, ONE_TO_MANY, MANY_TO_ONE, MANY_TO_MANY;

    /** True when the owning table of this relation holds a foreign key column. */
    public boolean isToOne() {
        return this == ONE_TO_ONE || this == MANY_TO_ONE;
    }
}
