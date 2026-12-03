package com.mdtl.appforge.workflow.expression;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * A small, safe expression language for rule and step conditions. It is a hand-written tokenizer + recursive
 * descent parser + tree-walking interpreter: no script engine, no SpEL, no reflection. Field references are only
 * ever resolved as map keys / list indexes inside the supplied context, so user input can never reach Java code.
 *
 * <pre>
 * expr       := or
 * or         := and ( '||' and )*
 * and        := unary ( '&&' unary )*
 * unary      := '!' unary | comparison
 * comparison := operand ( ('=='|'!='|'>'|'>='|'<'|'<=') operand | 'in' operand | 'contains' operand )?
 * operand    := number | string | true | false | null | '[' list ']' | '(' expr ')' | func '(' args ')' | path
 * path       := ident ( '.' ident | '.' digits )*
 * func       := isEmpty | length | lower | upper
 * </pre>
 *
 * Semantics: a missing field is null; comparisons with null (other than == / !=) are false; numbers compare
 * numerically (numeric strings are coerced); strings compare lexicographically; &amp;&amp; and || short-circuit and
 * use truthiness (null, false, 0, "" and empty collections are false).
 */
@Component
public class ExpressionEvaluator {

    public static final int MAX_LENGTH = 2000;
    public static final int MAX_DEPTH = 32;
    public static final int MAX_TOKENS = 500;

    /** Parses and evaluates; blank expressions evaluate to TRUE (a rule without a condition always fires). */
    public Object evaluate(String expression, Map<String, ?> context) {
        if (expression == null || expression.isBlank()) {
            return Boolean.TRUE;
        }
        Node node = parse(expression);
        return node.eval(context == null ? Map.of() : context);
    }

    /** Evaluates and converts the result to a boolean using truthiness. */
    public boolean test(String expression, Map<String, ?> context) {
        return truthy(evaluate(expression, context));
    }

    /** Throws {@link ExpressionException} if the expression is not syntactically valid. */
    public void validate(String expression) {
        if (expression != null && !expression.isBlank()) {
            parse(expression);
        }
    }

    Node parse(String expression) {
        if (expression.length() > MAX_LENGTH) {
            throw new ExpressionException("Expression is longer than " + MAX_LENGTH + " characters");
        }
        List<Token> tokens = new Lexer(expression).tokenize();
        Parser parser = new Parser(tokens);
        Node node = parser.parseExpression(0);
        parser.expect(TokenType.EOF, "end of expression");
        return node;
    }

    // ------------------------------------------------------------------ tokens

    enum TokenType {
        NUMBER, STRING, IDENT, TRUE, FALSE, NULL, IN, CONTAINS,
        EQ, NE, GT, GE, LT, LE, AND, OR, NOT, MINUS, LPAREN, RPAREN, LBRACKET, RBRACKET, COMMA, DOT, EOF
    }

    record Token(TokenType type, String text, int pos) {
    }

    static final class Lexer {
        private final String src;
        private int i;
        private final List<Token> out = new ArrayList<>();

        Lexer(String src) {
            this.src = src;
        }

        List<Token> tokenize() {
            while (true) {
                skipWhitespace();
                if (i >= src.length()) {
                    out.add(new Token(TokenType.EOF, "", i));
                    return out;
                }
                if (out.size() >= MAX_TOKENS) {
                    throw new ExpressionException("Expression has too many tokens (max " + MAX_TOKENS + ")");
                }
                int start = i;
                char c = src.charAt(i);
                if (Character.isDigit(c)) {
                    out.add(number(start));
                } else if (c == '\'' || c == '"') {
                    out.add(string(c, start));
                } else if (Character.isLetter(c) || c == '_') {
                    out.add(ident(start));
                } else {
                    out.add(symbol(c, start));
                }
            }
        }

        private void skipWhitespace() {
            while (i < src.length() && Character.isWhitespace(src.charAt(i))) {
                i++;
            }
        }

        private Token number(int start) {
            while (i < src.length() && Character.isDigit(src.charAt(i))) {
                i++;
            }
            if (i + 1 < src.length() && src.charAt(i) == '.' && Character.isDigit(src.charAt(i + 1))) {
                i++;
                while (i < src.length() && Character.isDigit(src.charAt(i))) {
                    i++;
                }
            }
            if (i < src.length() && (Character.isLetter(src.charAt(i)) || src.charAt(i) == '_')) {
                throw new ExpressionException("Invalid number at position " + start);
            }
            return new Token(TokenType.NUMBER, src.substring(start, i), start);
        }

        private Token string(char quote, int start) {
            i++;
            StringBuilder sb = new StringBuilder();
            while (i < src.length()) {
                char c = src.charAt(i++);
                if (c == quote) {
                    return new Token(TokenType.STRING, sb.toString(), start);
                }
                if (c == '\\') {
                    if (i >= src.length()) {
                        break;
                    }
                    char e = src.charAt(i++);
                    switch (e) {
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case '\\', '\'', '"' -> sb.append(e);
                        default -> throw new ExpressionException("Invalid escape \\" + e + " at position " + (i - 2));
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new ExpressionException("Unterminated string starting at position " + start);
        }

        private Token ident(int start) {
            while (i < src.length() && (Character.isLetterOrDigit(src.charAt(i)) || src.charAt(i) == '_')) {
                i++;
            }
            String word = src.substring(start, i);
            TokenType type = switch (word) {
                case "true" -> TokenType.TRUE;
                case "false" -> TokenType.FALSE;
                case "null" -> TokenType.NULL;
                case "in" -> TokenType.IN;
                case "contains" -> TokenType.CONTAINS;
                default -> TokenType.IDENT;
            };
            return new Token(type, word, start);
        }

        private Token symbol(char c, int start) {
            char next = i + 1 < src.length() ? src.charAt(i + 1) : '\0';
            TokenType two = null;
            if (c == '=' && next == '=') {
                two = TokenType.EQ;
            } else if (c == '!' && next == '=') {
                two = TokenType.NE;
            } else if (c == '>' && next == '=') {
                two = TokenType.GE;
            } else if (c == '<' && next == '=') {
                two = TokenType.LE;
            } else if (c == '&' && next == '&') {
                two = TokenType.AND;
            } else if (c == '|' && next == '|') {
                two = TokenType.OR;
            }
            if (two != null) {
                i += 2;
                return new Token(two, src.substring(start, i), start);
            }
            TokenType one = switch (c) {
                case '>' -> TokenType.GT;
                case '<' -> TokenType.LT;
                case '!' -> TokenType.NOT;
                case '-' -> TokenType.MINUS;
                case '(' -> TokenType.LPAREN;
                case ')' -> TokenType.RPAREN;
                case '[' -> TokenType.LBRACKET;
                case ']' -> TokenType.RBRACKET;
                case ',' -> TokenType.COMMA;
                case '.' -> TokenType.DOT;
                default -> throw new ExpressionException("Unexpected character '" + c + "' at position " + start);
            };
            i++;
            return new Token(one, String.valueOf(c), start);
        }
    }

    // ------------------------------------------------------------------ parser

    static final class Parser {
        private final List<Token> tokens;
        private int p;

        Parser(List<Token> tokens) {
            this.tokens = tokens;
        }

        private Token peek() {
            return tokens.get(p);
        }

        private boolean accept(TokenType type) {
            if (peek().type() == type) {
                p++;
                return true;
            }
            return false;
        }

        Token expect(TokenType type, String what) {
            Token t = peek();
            if (t.type() != type) {
                throw new ExpressionException("Expected " + what + " at position " + t.pos()
                        + (t.type() == TokenType.EOF ? " but the expression ended" : " but found '" + t.text() + "'"));
            }
            p++;
            return t;
        }

        private static void checkDepth(int depth) {
            if (depth > MAX_DEPTH) {
                throw new ExpressionException("Expression is nested too deeply (max " + MAX_DEPTH + ")");
            }
        }

        Node parseExpression(int depth) {
            checkDepth(depth);
            Node left = parseAnd(depth);
            while (accept(TokenType.OR)) {
                Node l = left;
                Node r = parseAnd(depth);
                left = ctx -> truthy(l.eval(ctx)) || truthy(r.eval(ctx));
            }
            return left;
        }

        private Node parseAnd(int depth) {
            Node left = parseUnary(depth);
            while (accept(TokenType.AND)) {
                Node l = left;
                Node r = parseUnary(depth);
                left = ctx -> truthy(l.eval(ctx)) && truthy(r.eval(ctx));
            }
            return left;
        }

        private Node parseUnary(int depth) {
            if (accept(TokenType.NOT)) {
                checkDepth(depth + 1);
                Node inner = parseUnary(depth + 1);
                return ctx -> !truthy(inner.eval(ctx));
            }
            return parseComparison(depth);
        }

        private Node parseComparison(int depth) {
            Node left = parseOperand(depth);
            TokenType op = peek().type();
            switch (op) {
                case EQ, NE, GT, GE, LT, LE, IN, CONTAINS -> p++;
                default -> {
                    return left;
                }
            }
            Node right = parseOperand(depth);
            return switch (op) {
                case EQ -> ctx -> valueEquals(left.eval(ctx), right.eval(ctx));
                case NE -> ctx -> !valueEquals(left.eval(ctx), right.eval(ctx));
                case GT -> ctx -> compare(left.eval(ctx), right.eval(ctx), c -> c > 0);
                case GE -> ctx -> compare(left.eval(ctx), right.eval(ctx), c -> c >= 0);
                case LT -> ctx -> compare(left.eval(ctx), right.eval(ctx), c -> c < 0);
                case LE -> ctx -> compare(left.eval(ctx), right.eval(ctx), c -> c <= 0);
                case IN -> ctx -> in(left.eval(ctx), right.eval(ctx));
                default -> ctx -> contains(left.eval(ctx), right.eval(ctx));
            };
        }

        private Node parseOperand(int depth) {
            Token t = peek();
            switch (t.type()) {
                case NUMBER -> {
                    p++;
                    BigDecimal n = new BigDecimal(t.text());
                    return ctx -> n;
                }
                case MINUS -> {
                    p++;
                    Token num = expect(TokenType.NUMBER, "a number after '-'");
                    BigDecimal n = new BigDecimal(num.text()).negate();
                    return ctx -> n;
                }
                case STRING -> {
                    p++;
                    String s = t.text();
                    return ctx -> s;
                }
                case TRUE -> {
                    p++;
                    return ctx -> Boolean.TRUE;
                }
                case FALSE -> {
                    p++;
                    return ctx -> Boolean.FALSE;
                }
                case NULL -> {
                    p++;
                    return ctx -> null;
                }
                case LPAREN -> {
                    p++;
                    Node inner = parseExpression(depth + 1);
                    expect(TokenType.RPAREN, "')'");
                    return inner;
                }
                case LBRACKET -> {
                    p++;
                    return parseList(depth + 1);
                }
                case IDENT -> {
                    return parseIdentifier(depth);
                }
                default -> throw new ExpressionException("Unexpected "
                        + (t.type() == TokenType.EOF ? "end of expression" : "'" + t.text() + "'")
                        + " at position " + t.pos());
            }
        }

        private Node parseList(int depth) {
            checkDepth(depth);
            List<Node> items = new ArrayList<>();
            if (!accept(TokenType.RBRACKET)) {
                do {
                    items.add(parseOperand(depth));
                } while (accept(TokenType.COMMA));
                expect(TokenType.RBRACKET, "']'");
            }
            return ctx -> {
                List<Object> values = new ArrayList<>(items.size());
                for (Node n : items) {
                    values.add(n.eval(ctx));
                }
                return values;
            };
        }

        private Node parseIdentifier(int depth) {
            Token first = expect(TokenType.IDENT, "a field name");
            if (peek().type() == TokenType.LPAREN) {
                return parseFunction(first, depth);
            }
            List<String> path = new ArrayList<>();
            path.add(first.text());
            while (accept(TokenType.DOT)) {
                Token seg = peek();
                if (seg.type() == TokenType.NUMBER && seg.text().chars().allMatch(Character::isDigit)) {
                    p++;
                } else if (seg.type() == TokenType.IDENT || seg.type() == TokenType.IN
                        || seg.type() == TokenType.CONTAINS) {
                    p++;
                } else {
                    throw new ExpressionException("Expected a field name after '.' at position " + seg.pos());
                }
                path.add(seg.text());
            }
            if (peek().type() == TokenType.LPAREN) {
                throw new ExpressionException("Method calls are not allowed: '" + String.join(".", path) + "('");
            }
            List<String> segments = List.copyOf(path);
            return ctx -> resolve(ctx, segments);
        }

        private Node parseFunction(Token name, int depth) {
            String fn = name.text();
            if (!List.of("isEmpty", "length", "lower", "upper").contains(fn)) {
                throw new ExpressionException("Unknown function '" + fn + "' at position " + name.pos());
            }
            expect(TokenType.LPAREN, "'('");
            Node arg = parseExpression(depth + 1);
            expect(TokenType.RPAREN, "')' (functions take exactly one argument)");
            return switch (fn) {
                case "isEmpty" -> ctx -> isEmpty(arg.eval(ctx));
                case "length" -> ctx -> length(arg.eval(ctx));
                case "lower" -> ctx -> {
                    Object v = arg.eval(ctx);
                    return v == null ? null : String.valueOf(v).toLowerCase(Locale.ROOT);
                };
                default -> ctx -> {
                    Object v = arg.eval(ctx);
                    return v == null ? null : String.valueOf(v).toUpperCase(Locale.ROOT);
                };
            };
        }
    }

    @FunctionalInterface
    interface Node {
        Object eval(Map<String, ?> ctx);
    }

    // ------------------------------------------------------------------ semantics

    static Object resolve(Map<String, ?> ctx, List<String> path) {
        Object current = ctx;
        for (String seg : path) {
            if (current instanceof Map<?, ?> m) {
                current = m.get(seg);
            } else if (current instanceof List<?> list && seg.chars().allMatch(Character::isDigit)) {
                int idx;
                try {
                    idx = Integer.parseInt(seg);
                } catch (NumberFormatException e) {
                    return null;
                }
                current = idx < list.size() ? list.get(idx) : null;
            } else {
                return null;
            }
        }
        return current;
    }

    public static boolean truthy(Object v) {
        if (v == null) {
            return false;
        }
        if (v instanceof Boolean b) {
            return b;
        }
        if (v instanceof Number n) {
            return toDecimal(n).signum() != 0;
        }
        if (v instanceof String s) {
            return !s.isEmpty();
        }
        if (v instanceof Collection<?> c) {
            return !c.isEmpty();
        }
        if (v instanceof Map<?, ?> m) {
            return !m.isEmpty();
        }
        return true;
    }

    static boolean isEmpty(Object v) {
        if (v == null) {
            return true;
        }
        if (v instanceof String s) {
            return s.isBlank();
        }
        if (v instanceof Collection<?> c) {
            return c.isEmpty();
        }
        if (v instanceof Map<?, ?> m) {
            return m.isEmpty();
        }
        return false;
    }

    static Object length(Object v) {
        if (v == null) {
            return BigDecimal.ZERO;
        }
        if (v instanceof Collection<?> c) {
            return BigDecimal.valueOf(c.size());
        }
        if (v instanceof Map<?, ?> m) {
            return BigDecimal.valueOf(m.size());
        }
        return BigDecimal.valueOf(String.valueOf(v).length());
    }

    static BigDecimal toDecimal(Number n) {
        if (n instanceof BigDecimal d) {
            return d;
        }
        if (n instanceof Double d && (d.isNaN() || d.isInfinite())) {
            throw new ExpressionException("Not a finite number: " + d);
        }
        if (n instanceof Float f && (f.isNaN() || f.isInfinite())) {
            throw new ExpressionException("Not a finite number: " + f);
        }
        return new BigDecimal(n.toString());
    }

    /** Number, or numeric string; otherwise null. */
    static BigDecimal asNumber(Object v) {
        if (v instanceof Number n) {
            return toDecimal(n);
        }
        if (v instanceof String s && s.length() <= 40) {
            String t = s.trim();
            if (t.matches("-?\\d+(\\.\\d+)?")) {
                return new BigDecimal(t);
            }
        }
        return null;
    }

    static boolean valueEquals(Object a, Object b) {
        if (a == null || b == null) {
            return a == null && b == null;
        }
        if (a instanceof Number || b instanceof Number) {
            BigDecimal x = asNumber(a);
            BigDecimal y = asNumber(b);
            return x != null && y != null && x.compareTo(y) == 0;
        }
        if (a instanceof Boolean || b instanceof Boolean) {
            return String.valueOf(a).equalsIgnoreCase(String.valueOf(b));
        }
        return Objects.equals(a, b);
    }

    interface CompareTest {
        boolean test(int c);
    }

    static boolean compare(Object a, Object b, CompareTest test) {
        if (a == null || b == null) {
            return false;
        }
        BigDecimal x = asNumber(a);
        BigDecimal y = asNumber(b);
        if (x != null && y != null && (a instanceof Number || b instanceof Number)) {
            return test.test(x.compareTo(y));
        }
        if (a instanceof String s && b instanceof String t) {
            if (x != null && y != null) {
                return test.test(x.compareTo(y));
            }
            return test.test(s.compareTo(t));
        }
        throw new ExpressionException("Cannot compare " + typeName(a) + " with " + typeName(b));
    }

    static boolean in(Object needle, Object haystack) {
        if (haystack == null) {
            return false;
        }
        if (haystack instanceof Collection<?> c) {
            for (Object o : c) {
                if (valueEquals(needle, o)) {
                    return true;
                }
            }
            return false;
        }
        if (haystack instanceof String s) {
            return needle != null && s.contains(String.valueOf(needle));
        }
        throw new ExpressionException("'in' needs a list on the right, not " + typeName(haystack));
    }

    static boolean contains(Object container, Object item) {
        if (container == null) {
            return false;
        }
        if (container instanceof String s) {
            return item != null && s.contains(String.valueOf(item));
        }
        if (container instanceof Collection<?> c) {
            return in(item, c);
        }
        if (container instanceof Map<?, ?> m) {
            return item != null && m.containsKey(String.valueOf(item));
        }
        throw new ExpressionException("'contains' needs a string or list on the left, not " + typeName(container));
    }

    private static String typeName(Object v) {
        if (v instanceof Number) {
            return "number";
        }
        if (v instanceof String) {
            return "string";
        }
        if (v instanceof Boolean) {
            return "boolean";
        }
        if (v instanceof Collection<?>) {
            return "list";
        }
        if (v instanceof Map<?, ?>) {
            return "object";
        }
        return "value";
    }
}
