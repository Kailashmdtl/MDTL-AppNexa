package com.mdtl.appforge.template.validation;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.service.generator.EntityModel;
import com.mdtl.appforge.template.service.generator.Naming;

import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Naming and type rules for entity models. Names must be valid Java identifiers, safe as SQL identifiers
 * and must not be a Java keyword or SQL Server reserved word. Returns a list of messages (empty = valid).
 */
public final class EntityModelValidator {

    public static final Pattern ENTITY_NAME = Pattern.compile("^[A-Z][A-Za-z0-9]{0,63}$");
    public static final Pattern MEMBER_NAME = Pattern.compile("^[a-z][A-Za-z0-9]{0,63}$");
    public static final Pattern TABLE_NAME = Pattern.compile("^[a-z][a-z0-9_]{0,127}$");
    public static final Pattern ENUM_VALUE = Pattern.compile("^[A-Z][A-Z0-9_]{0,63}$");

    /** Java keywords/literals, SQL Server reserved words and names that clash with generated code. */
    public static final Set<String> RESERVED = Set.of(
            // Java
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
            "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float", "for",
            "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native", "new",
            "package", "private", "protected", "public", "return", "short", "static", "strictfp", "super",
            "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile", "while",
            "true", "false", "null", "var", "record", "yield", "sealed", "permits",
            // SQL Server
            "add", "all", "alter", "and", "any", "as", "asc", "authorization", "backup", "begin", "between",
            "browse", "bulk", "by", "cascade", "check", "checkpoint", "close", "clustered", "coalesce", "collate",
            "column", "commit", "compute", "constraint", "contains", "containstable", "convert", "create",
            "cross", "current", "cursor", "database", "dbcc", "deallocate", "declare", "delete", "deny", "desc",
            "disk", "distinct", "distributed", "drop", "dump", "end", "errlvl", "escape", "except", "exec",
            "execute", "exists", "exit", "external", "fetch", "file", "fillfactor", "foreign", "freetext",
            "from", "full", "function", "grant", "group", "having", "holdlock", "identity", "identitycol",
            "in", "index", "inner", "insert", "intersect", "into", "is", "join", "key", "kill", "left", "like",
            "lineno", "load", "merge", "national", "nocheck", "nonclustered", "not", "nullif", "of", "off",
            "offsets", "on", "open", "option", "or", "order", "outer", "over", "percent", "pivot", "plan",
            "precision", "primary", "print", "proc", "procedure", "raiserror", "read", "readtext", "reconfigure",
            "references", "replication", "restore", "restrict", "revert", "revoke", "right", "rollback",
            "rowcount", "rowguidcol", "rule", "save", "schema", "select", "session_user", "set", "setuser",
            "shutdown", "some", "statistics", "system_user", "table", "tablesample", "textsize", "then", "to",
            "top", "tran", "transaction", "trigger", "truncate", "union", "unique", "unpivot", "update",
            "updatetext", "use", "user", "values", "varying", "view", "waitfor", "when", "where", "with",
            "writetext", "date", "time", "timestamp",
            // clashes with generated code / java.lang
            "object", "string", "integer", "system", "entity", "list", "map", "optional");

    private EntityModelValidator() {
    }

    public static boolean isReserved(String name) {
        return name != null && RESERVED.contains(name.toLowerCase(Locale.ROOT));
    }

    /** Validates one model on its own (relation targets are not checked). */
    public static List<String> validate(EntityModel m) {
        List<String> errors = new ArrayList<>();
        String entity = m.name();
        checkName(errors, "Entity name", entity, ENTITY_NAME,
                "must start with an upper-case letter and contain only letters and digits");
        checkName(errors, "Table name of " + entity, m.tableName(), TABLE_NAME,
                "must be lower-case letters, digits and underscores, starting with a letter");

        Set<String> members = new HashSet<>();
        Set<String> columns = new HashSet<>(Set.of("id", "created_at", "updated_at"));
        for (FieldDefinition f : m.fields()) {
            String where = entity + "." + f.name();
            if (!checkName(errors, "Field " + where, f.name(), MEMBER_NAME,
                    "must start with a lower-case letter and contain only letters and digits")) {
                continue;
            }
            if ("id".equalsIgnoreCase(f.name())) {
                errors.add("Field " + where + " is reserved: an id column is always generated");
                continue;
            }
            if (!members.add(f.name().toLowerCase(Locale.ROOT)) || !columns.add(Naming.snake(f.name()))) {
                errors.add("Field " + where + " is defined more than once");
            }
            checkField(errors, where, f);
        }
        for (RelationDefinition r : m.relations()) {
            String where = entity + "." + r.name();
            if (!checkName(errors, "Relation " + where, r.name(), MEMBER_NAME,
                    "must start with a lower-case letter and contain only letters and digits")) {
                continue;
            }
            if (!members.add(r.name().toLowerCase(Locale.ROOT))
                    || (r.type().isToOne() && !columns.add(Naming.snake(r.name()) + "_id"))) {
                errors.add("Relation " + where + " clashes with another field or relation");
            }
            if (r.type() == null) {
                errors.add("Relation " + where + " needs a type");
            }
            checkName(errors, "Target entity of " + where, r.targetEntity(), ENTITY_NAME,
                    "must be an entity name");
        }
        return errors;
    }

    /** Validates every model of one application, including duplicate names and relation targets. */
    public static List<String> validateAll(Collection<EntityModel> models) {
        List<String> errors = new ArrayList<>();
        Set<String> names = new HashSet<>();
        Set<String> tables = new HashSet<>();
        for (EntityModel m : models) {
            errors.addAll(validate(m));
            if (m.name() != null && !names.add(m.name().toLowerCase(Locale.ROOT))) {
                errors.add("Entity " + m.name() + " is defined more than once");
            }
            if (m.tableName() != null && !tables.add(m.tableName().toLowerCase(Locale.ROOT))) {
                errors.add("Table " + m.tableName() + " is used by more than one entity");
            }
        }
        for (EntityModel m : models) {
            for (RelationDefinition r : m.relations()) {
                if (r.targetEntity() != null && !names.contains(r.targetEntity().toLowerCase(Locale.ROOT))) {
                    errors.add("Relation " + m.name() + "." + r.name() + " targets unknown entity "
                            + r.targetEntity());
                }
            }
        }
        return errors;
    }

    private static void checkField(List<String> errors, String where, FieldDefinition f) {
        FieldType t = f.type();
        if (t == null) {
            errors.add("Field " + where + " needs a type");
            return;
        }
        if (t == FieldType.ENUM) {
            if (f.enumName() != null) {
                checkName(errors, "Enum type of " + where, f.enumName(), ENTITY_NAME,
                        "must start with an upper-case letter and contain only letters and digits");
            }
            List<String> values = f.enumValues() == null ? List.of() : f.enumValues();
            if (values.isEmpty()) {
                errors.add("Field " + where + " of type ENUM needs at least one value");
            }
            Set<String> seen = new HashSet<>();
            for (String v : values) {
                if (v == null || !ENUM_VALUE.matcher(v).matches()) {
                    errors.add("Enum value '" + v + "' of " + where + " must be UPPER_CASE letters, digits, _");
                } else if (!seen.add(v)) {
                    errors.add("Enum value " + v + " of " + where + " is repeated");
                }
            }
        } else if (f.enumValues() != null && !f.enumValues().isEmpty()) {
            errors.add("Field " + where + " has enum values but is not of type ENUM");
        }
        if ((f.min() != null || f.max() != null) && !t.isNumeric()) {
            errors.add("Field " + where + ": min/max are only allowed on numeric fields");
        }
        if (f.min() != null && f.max() != null && f.min().compareTo(f.max()) > 0) {
            errors.add("Field " + where + ": min is greater than max");
        }
        if ((f.minLength() != null || f.maxLength() != null || f.pattern() != null) && !t.isText()) {
            errors.add("Field " + where + ": minLength/maxLength/pattern are only allowed on text fields");
        }
        if (f.maxLength() != null && (f.maxLength() < 1 || (t == FieldType.STRING && f.maxLength() > 4000))) {
            errors.add("Field " + where + ": maxLength must be between 1 and 4000");
        }
        if (f.minLength() != null && f.minLength() < 0) {
            errors.add("Field " + where + ": minLength must not be negative");
        }
        if (f.minLength() != null && f.maxLength() != null && f.minLength() > f.maxLength()) {
            errors.add("Field " + where + ": minLength is greater than maxLength");
        }
        if (f.pattern() != null) {
            try {
                Pattern.compile(f.pattern());
            } catch (PatternSyntaxException e) {
                errors.add("Field " + where + ": pattern is not a valid regular expression");
            }
        }
        if (f.unique() && t == FieldType.TEXT) {
            errors.add("Field " + where + ": TEXT fields cannot be unique");
        }
    }

    private static boolean checkName(List<String> errors, String what, String name, Pattern pattern, String rule) {
        if (name == null || name.isBlank()) {
            errors.add(what + " is required");
            return false;
        }
        if (!pattern.matcher(name).matches()) {
            errors.add(what + " '" + name + "' " + rule);
            return false;
        }
        if (isReserved(name)) {
            errors.add(what + " '" + name + "' is a reserved word");
            return false;
        }
        return true;
    }
}
