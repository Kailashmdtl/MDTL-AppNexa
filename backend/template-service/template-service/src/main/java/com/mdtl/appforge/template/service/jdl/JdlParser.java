package com.mdtl.appforge.template.service.jdl;

import com.mdtl.appforge.template.constants.FieldType;
import com.mdtl.appforge.template.constants.RelationType;
import com.mdtl.appforge.template.dto.request.FieldDefinition;
import com.mdtl.appforge.template.dto.request.RelationDefinition;
import com.mdtl.appforge.template.service.generator.EntityModel;
import com.mdtl.appforge.template.service.generator.Naming;
import com.mdtl.appforge.template.service.jdl.JdlLexer.Kind;
import com.mdtl.appforge.template.service.jdl.JdlLexer.Token;

import java.math.BigDecimal;
import java.util.*;

/**
 * Hand-written parser for a JDL-like subset (see README):
 * <pre>
 * entity Employee (employees) { name String required maxlength(100), salary BigDecimal min(0), status Status }
 * enum Status { ACTIVE, LEFT }
 * relationship ManyToOne { Employee{department required} to Department }
 * relationship OneToMany { Department{employees} to Employee{department} }
 * </pre>
 * Deployment / application options (paginate, dto, service, ...) are skipped.
 */
public final class JdlParser {

    private static final Map<String, FieldType> TYPES = Map.ofEntries(
            Map.entry("string", FieldType.STRING), Map.entry("uuid", FieldType.STRING),
            Map.entry("textblob", FieldType.TEXT), Map.entry("text", FieldType.TEXT),
            Map.entry("integer", FieldType.INTEGER), Map.entry("int", FieldType.INTEGER),
            Map.entry("long", FieldType.LONG),
            Map.entry("bigdecimal", FieldType.DECIMAL), Map.entry("float", FieldType.DECIMAL),
            Map.entry("double", FieldType.DECIMAL), Map.entry("decimal", FieldType.DECIMAL),
            Map.entry("boolean", FieldType.BOOLEAN),
            Map.entry("localdate", FieldType.DATE), Map.entry("date", FieldType.DATE),
            Map.entry("instant", FieldType.DATETIME), Map.entry("zoneddatetime", FieldType.DATETIME),
            Map.entry("localdatetime", FieldType.DATETIME), Map.entry("datetime", FieldType.DATETIME));

    private static final Map<String, RelationType> RELATIONS = Map.of(
            "onetoone", RelationType.ONE_TO_ONE, "onetomany", RelationType.ONE_TO_MANY,
            "manytoone", RelationType.MANY_TO_ONE, "manytomany", RelationType.MANY_TO_MANY);

    private static final Set<String> TOP_LEVEL = Set.of("entity", "enum", "relationship");

    private final List<Token> tokens;
    private int pos;

    private final Map<String, EntityBuilder> entities = new LinkedHashMap<>();
    private final Map<String, List<String>> enums = new HashMap<>();
    private final List<PendingField> enumFields = new ArrayList<>();

    private JdlParser(String text) {
        this.tokens = JdlLexer.tokenize(text);
    }

    /** Parses JDL text into entity models (declaration order). Throws JdlParseException on any error. */
    public static List<EntityModel> parse(String text) {
        return new JdlParser(text).run();
    }

    private List<EntityModel> run() {
        List<Runnable> relationships = new ArrayList<>();
        while (!peek().is(Kind.EOF)) {
            Token t = peek();
            if (t.isWord("entity")) {
                parseEntity();
            } else if (t.isWord("enum")) {
                parseEnum();
            } else if (t.isWord("relationship")) {
                relationships.addAll(parseRelationship());
            } else if (t.is(Kind.IDENT)) {
                skipOption();
            } else {
                throw error(t, "expected 'entity', 'enum' or 'relationship' but found " + t);
            }
        }
        resolveEnums();
        relationships.forEach(Runnable::run);
        if (entities.isEmpty()) {
            throw new JdlParseException(peek().line(), "no entity declared");
        }
        return entities.values().stream().map(EntityBuilder::build).toList();
    }

    // entity Name (table_name)? { field Type validations* (,)? ... }?
    private void parseEntity() {
        next();
        Token name = expect(Kind.IDENT, "entity name");
        String table = null;
        if (accept(Kind.LPAREN)) {
            table = expect(Kind.IDENT, "table name").text();
            expect(Kind.RPAREN, "')'");
        }
        if (entities.containsKey(name.text())) {
            throw error(name, "entity " + name.text() + " is declared twice");
        }
        EntityBuilder entity = new EntityBuilder(name.text(), table);
        entities.put(name.text(), entity);
        if (!accept(Kind.LBRACE)) {
            return;
        }
        while (!accept(Kind.RBRACE)) {
            parseField(entity);
            accept(Kind.COMMA);
        }
    }

    private void parseField(EntityBuilder entity) {
        Token fieldName = expect(Kind.IDENT, "field name");
        Token typeToken = expect(Kind.IDENT, "type of field " + fieldName.text());
        FieldType type = TYPES.get(typeToken.text().toLowerCase(Locale.ROOT));
        String enumName = null;
        if (type == null) {
            type = FieldType.ENUM;
            enumName = typeToken.text();
        }
        boolean required = false;
        boolean unique = false;
        BigDecimal min = null;
        BigDecimal max = null;
        Integer minLength = null;
        Integer maxLength = null;
        String pattern = null;
        while (isValidation(peek(), peek(1))) {
            Token v = next();
            switch (v.text().toLowerCase(Locale.ROOT)) {
                case "required" -> required = true;
                case "unique" -> unique = true;
                case "min" -> min = numberArg(v);
                case "max" -> max = numberArg(v);
                case "minlength" -> minLength = intArg(v);
                case "maxlength" -> maxLength = intArg(v);
                case "pattern" -> {
                    expect(Kind.LPAREN, "'(' after pattern");
                    Token p = next();
                    if (!p.is(Kind.REGEX) && !p.is(Kind.STRING)) {
                        throw error(p, "pattern needs /regex/ or a quoted string");
                    }
                    pattern = p.text();
                    expect(Kind.RPAREN, "')'");
                }
                default -> throw error(v, "unknown validation " + v + " on field " + fieldName.text());
            }
        }
        FieldDefinition f = new FieldDefinition(fieldName.text(), type, enumName, null, required, unique, min, max,
                minLength, maxLength, pattern);
        int index = entity.fields.size();
        entity.fields.add(f);
        if (enumName != null) {
            enumFields.add(new PendingField(entity, index, typeToken));
        }
    }

    /** required / unique are flags; min, max, minlength, maxlength, pattern only count when followed by '('. */
    private static boolean isValidation(Token t, Token after) {
        if (!t.is(Kind.IDENT)) {
            return false;
        }
        return switch (t.text().toLowerCase(Locale.ROOT)) {
            case "required", "unique" -> true;
            case "min", "max", "minlength", "maxlength", "pattern" -> after.is(Kind.LPAREN);
            default -> false;
        };
    }

    // enum Name { A, B (label), C }
    private void parseEnum() {
        next();
        Token name = expect(Kind.IDENT, "enum name");
        expect(Kind.LBRACE, "'{'");
        List<String> values = new ArrayList<>();
        while (!accept(Kind.RBRACE)) {
            values.add(expect(Kind.IDENT, "enum value").text());
            if (accept(Kind.LPAREN)) {
                while (!accept(Kind.RPAREN)) {
                    if (next().is(Kind.EOF)) {
                        throw error(peek(), "unterminated enum value label");
                    }
                }
            }
            accept(Kind.COMMA);
        }
        if (values.isEmpty()) {
            throw error(name, "enum " + name.text() + " has no values");
        }
        if (enums.put(name.text(), values) != null) {
            throw error(name, "enum " + name.text() + " is declared twice");
        }
    }

    // relationship ManyToOne { A{field required?} to B{field?}, ... }
    private List<Runnable> parseRelationship() {
        next();
        Token typeToken = expect(Kind.IDENT, "relationship type");
        RelationType type = RELATIONS.get(typeToken.text().toLowerCase(Locale.ROOT));
        if (type == null) {
            throw error(typeToken, "unknown relationship type " + typeToken
                    + " (use OneToOne, OneToMany, ManyToOne or ManyToMany)");
        }
        expect(Kind.LBRACE, "'{'");
        List<Runnable> actions = new ArrayList<>();
        while (!accept(Kind.RBRACE)) {
            Side from = parseSide();
            Token to = expect(Kind.IDENT, "'to'");
            if (!to.text().equals("to")) {
                throw error(to, "expected 'to' but found " + to);
            }
            Side target = parseSide();
            actions.add(() -> addRelation(type, from, target));
            accept(Kind.COMMA);
        }
        return actions;
    }

    private Side parseSide() {
        Token entity = expect(Kind.IDENT, "entity name");
        String field = null;
        boolean required = false;
        if (accept(Kind.LBRACE)) {
            field = expect(Kind.IDENT, "relationship field name").text();
            if (accept(Kind.LPAREN)) {
                expect(Kind.IDENT, "display field");
                expect(Kind.RPAREN, "')'");
            }
            if (peek().isWord("required")) {
                next();
                required = true;
            }
            expect(Kind.RBRACE, "'}'");
        }
        return new Side(entity, field, required);
    }

    private void addRelation(RelationType type, Side from, Side to) {
        EntityBuilder source = entityOf(from);
        EntityBuilder target = entityOf(to);
        boolean many = type == RelationType.ONE_TO_MANY || type == RelationType.MANY_TO_MANY;
        String name = from.field() != null ? from.field()
                : Naming.lowerFirst(many ? Naming.plural(target.name) : target.name);
        source.relations.add(new RelationDefinition(name, type, target.name, from.required()));
        if (type == RelationType.ONE_TO_MANY && to.field() != null) {
            // the "many" side gets the foreign key back to the owner
            target.relations.add(new RelationDefinition(to.field(), RelationType.MANY_TO_ONE, source.name,
                    to.required()));
        }
    }

    private EntityBuilder entityOf(Side side) {
        EntityBuilder e = entities.get(side.entity().text());
        if (e == null) {
            throw error(side.entity(), "relationship uses undeclared entity " + side.entity().text());
        }
        return e;
    }

    private void resolveEnums() {
        for (PendingField p : enumFields) {
            FieldDefinition f = p.entity().fields.get(p.index());
            List<String> values = enums.get(f.enumName());
            if (values == null) {
                throw error(p.typeToken(), "unknown type " + p.typeToken() + " for field " + f.name());
            }
            p.entity().fields.set(p.index(), new FieldDefinition(f.name(), f.type(), f.enumName(), values,
                    f.required(), f.unique(), f.min(), f.max(), f.minLength(), f.maxLength(), f.pattern()));
        }
    }

    /** Skips an unsupported statement (paginate, dto, service, application { ... }, ...). */
    private void skipOption() {
        int depth = 0;
        next();
        while (!peek().is(Kind.EOF)) {
            Token t = peek();
            if (depth == 0 && t.is(Kind.IDENT) && TOP_LEVEL.contains(t.text())) {
                return;
            }
            if (t.is(Kind.LBRACE)) {
                depth++;
            } else if (t.is(Kind.RBRACE)) {
                depth--;
                if (depth == 0) {
                    next();
                    return;
                }
            }
            next();
        }
    }

    private BigDecimal numberArg(Token v) {
        expect(Kind.LPAREN, "'(' after " + v.text());
        Token n = expect(Kind.NUMBER, "number");
        expect(Kind.RPAREN, "')'");
        try {
            return new BigDecimal(n.text());
        } catch (NumberFormatException e) {
            throw error(n, "invalid number " + n);
        }
    }

    private Integer intArg(Token v) {
        BigDecimal n = numberArg(v);
        try {
            return n.intValueExact();
        } catch (ArithmeticException e) {
            throw error(v, v.text() + " needs a whole number");
        }
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private Token peek(int ahead) {
        return tokens.get(Math.min(pos + ahead, tokens.size() - 1));
    }

    private Token next() {
        Token t = tokens.get(pos);
        if (!t.is(Kind.EOF)) {
            pos++;
        }
        return t;
    }

    private boolean accept(Kind kind) {
        if (peek().is(kind)) {
            next();
            return true;
        }
        if (kind == Kind.RBRACE && peek().is(Kind.EOF)) {
            throw error(peek(), "missing '}'");
        }
        return false;
    }

    private Token expect(Kind kind, String what) {
        Token t = peek();
        if (!t.is(kind)) {
            throw error(t, "expected " + what + " but found " + t);
        }
        return next();
    }

    private static JdlParseException error(Token t, String message) {
        return new JdlParseException(t.line(), message);
    }

    private record Side(Token entity, String field, boolean required) {
    }

    private record PendingField(EntityBuilder entity, int index, Token typeToken) {
    }

    private static final class EntityBuilder {
        final String name;
        final String table;
        final List<FieldDefinition> fields = new ArrayList<>();
        final List<RelationDefinition> relations = new ArrayList<>();

        EntityBuilder(String name, String table) {
            this.name = name;
            this.table = table;
        }

        EntityModel build() {
            return new EntityModel(name, table, null, fields, relations);
        }
    }
}
