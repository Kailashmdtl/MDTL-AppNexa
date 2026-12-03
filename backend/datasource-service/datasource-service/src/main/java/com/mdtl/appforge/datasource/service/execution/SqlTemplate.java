package com.mdtl.appforge.datasource.service.execution;

import com.mdtl.appforge.datasource.exception.BusinessRuleException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns SQL with {{name}} placeholders into JDBC SQL with '?' markers plus the ordered parameter names.
 * Values are never concatenated into the SQL: they are bound later via PreparedStatement.
 * Placeholders inside string literals, quoted identifiers and comments are left untouched.
 */
public final class SqlTemplate {

    private static final Pattern NAME = Pattern.compile("^[A-Za-z_][A-Za-z0-9_.]*$");
    private static final Pattern WORD = Pattern.compile("[A-Za-z_]+");
    private static final Set<String> READ_START = Set.of("SELECT", "WITH");
    private static final Set<String> WRITE_WORDS = Set.of("INSERT", "UPDATE", "DELETE", "MERGE", "DROP", "ALTER",
            "CREATE", "TRUNCATE", "EXEC", "EXECUTE", "GRANT", "REVOKE", "INTO", "CALL", "UPSERT",
            "DECLARE", "BACKUP", "RESTORE", "SHUTDOWN", "KILL", "DENY");

    private SqlTemplate() {
    }

    public record ParsedSql(String sql, List<String> parameterNames) {
    }

    public static ParsedSql parse(String template) {
        if (template == null || template.isBlank()) {
            throw new BusinessRuleException("SQL text is empty");
        }
        StringBuilder out = new StringBuilder(template.length());
        List<String> names = new ArrayList<>();
        int i = 0;
        int n = template.length();
        while (i < n) {
            char c = template.charAt(i);
            int skipTo = skipNonCode(template, i);
            if (skipTo > i) {
                out.append(template, i, skipTo);
                i = skipTo;
                continue;
            }
            if (c == '{' && i + 1 < n && template.charAt(i + 1) == '{') {
                int end = template.indexOf("}}", i + 2);
                if (end < 0) {
                    throw new BusinessRuleException("Unclosed '{{' in SQL at position " + i);
                }
                String name = template.substring(i + 2, end).trim();
                if (!NAME.matcher(name).matches()) {
                    throw new BusinessRuleException("Invalid parameter name '{{" + name + "}}'");
                }
                names.add(name);
                out.append('?');
                i = end + 2;
                continue;
            }
            out.append(c);
            i++;
        }
        return new ParsedSql(out.toString(), List.copyOf(names));
    }

    /**
     * Read-only check: one statement, starting with SELECT or WITH, without data-changing keywords
     * outside literals and comments.
     */
    public static boolean isReadOnlyStatement(String sql) {
        String code = codeOnly(sql).trim();
        while (code.endsWith(";")) {
            code = code.substring(0, code.length() - 1).trim();
        }
        if (code.isEmpty() || code.contains(";")) {
            return false;
        }
        Matcher m = WORD.matcher(code);
        boolean first = true;
        while (m.find()) {
            String w = m.group().toUpperCase(Locale.ROOT);
            if (first) {
                if (!READ_START.contains(w)) {
                    return false;
                }
                first = false;
            } else if (WRITE_WORDS.contains(w)) {
                return false;
            }
        }
        return !first;
    }

    /** The SQL with string literals, quoted identifiers and comments replaced by spaces. */
    static String codeOnly(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        int i = 0;
        while (i < sql.length()) {
            int skipTo = skipNonCode(sql, i);
            if (skipTo > i) {
                out.append(" ".repeat(skipTo - i));
                i = skipTo;
            } else {
                out.append(sql.charAt(i++));
            }
        }
        return out.toString();
    }

    /** If position i starts a literal, quoted identifier or comment, returns the index just after it; else i. */
    private static int skipNonCode(String s, int i) {
        int n = s.length();
        char c = s.charAt(i);
        if (c == '\'' || c == '"' || c == '`' || c == '[') {
            char close = c == '[' ? ']' : c;
            int j = i + 1;
            while (j < n) {
                if (s.charAt(j) == close) {
                    if (j + 1 < n && s.charAt(j + 1) == close) {
                        j += 2;
                        continue;
                    }
                    return j + 1;
                }
                j++;
            }
            return n;
        }
        if (c == '-' && i + 1 < n && s.charAt(i + 1) == '-') {
            int end = s.indexOf('\n', i);
            return end < 0 ? n : end;
        }
        if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
            int end = s.indexOf("*/", i + 2);
            return end < 0 ? n : end + 2;
        }
        return i;
    }
}
