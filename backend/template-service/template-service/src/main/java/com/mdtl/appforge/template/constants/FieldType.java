package com.mdtl.appforge.template.constants;

public enum FieldType {
    STRING, TEXT, INTEGER, LONG, DECIMAL, BOOLEAN, DATE, DATETIME, ENUM;

    public boolean isNumeric() {
        return this == INTEGER || this == LONG || this == DECIMAL;
    }

    public boolean isText() {
        return this == STRING || this == TEXT;
    }
}
