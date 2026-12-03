package com.mdtl.appforge.template.service.generator;

import java.util.Locale;

/** Name conversions used by the generators: EmployeeLeave -> employee_leave / employee-leave / employeeLeave. */
public final class Naming {

    private Naming() {
    }

    public static String snake(String name) {
        if (name == null) {
            return null;
        }
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replaceAll("([A-Z])([A-Z][a-z])", "$1_$2")
                .toLowerCase(Locale.ROOT);
    }

    public static String kebab(String name) {
        return snake(name).replace('_', '-');
    }

    public static String lowerFirst(String s) {
        return s == null || s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    public static String upperFirst(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Simple English plural: employee -> employees, category -> categories, box -> boxes. */
    public static String plural(String s) {
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.endsWith("y") && s.length() > 1 && "aeiou".indexOf(lower.charAt(lower.length() - 2)) < 0) {
            return s.substring(0, s.length() - 1) + "ies";
        }
        if (lower.endsWith("s") || lower.endsWith("x") || lower.endsWith("z") || lower.endsWith("ch")
                || lower.endsWith("sh")) {
            return s + "es";
        }
        return s + "s";
    }

    /** "employeeName" -> "Employee Name". */
    public static String label(String s) {
        String spaced = s.replaceAll("([a-z0-9])([A-Z])", "$1 $2").replace('_', ' ');
        return upperFirst(spaced);
    }
}
