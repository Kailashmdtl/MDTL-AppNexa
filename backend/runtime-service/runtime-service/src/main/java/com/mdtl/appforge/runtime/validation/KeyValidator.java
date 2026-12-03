package com.mdtl.appforge.runtime.validation;

import com.mdtl.appforge.runtime.exception.BusinessRuleException;

import java.util.regex.Pattern;

/** Collection keys and filter field names: letters, digits, '_' and '-', max 100 chars. */
public final class KeyValidator {

    private static final Pattern KEY = Pattern.compile("^[A-Za-z0-9_-]{1,100}$");

    private KeyValidator() {
    }

    public static String require(String value, String what) {
        if (value == null || !KEY.matcher(value).matches()) {
            throw new BusinessRuleException("Invalid " + what + ": " + value);
        }
        return value;
    }
}
