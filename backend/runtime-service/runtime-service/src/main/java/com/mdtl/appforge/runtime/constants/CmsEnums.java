package com.mdtl.appforge.runtime.constants;

/** Enumerations of the CMS and site-member features (Phase W1). */
public final class CmsEnums {

    /** CMS collection field types. */
    public enum FieldType {
        TEXT, RICH_TEXT, NUMBER, BOOLEAN, DATE, IMAGE, URL, REFERENCE, TAGS
    }

    /** Who may read a collection through the public site endpoints. */
    public enum ReadPermission {
        ANYONE, MEMBERS, ADMIN
    }

    /** Who may write to a collection through the public form-submit endpoint. */
    public enum WritePermission {
        ADMIN, MEMBERS, ANYONE
    }

    public enum MemberStatus {
        PENDING, ACTIVE, BLOCKED
    }

    private CmsEnums() {
    }
}
