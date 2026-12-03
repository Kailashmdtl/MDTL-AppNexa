package com.mdtl.appforge.template.service.jdl;

import java.util.ArrayList;
import java.util.List;

/** Splits JDL text into tokens. Skips whitespace, // line comments and block comments. */
final class JdlLexer {

    enum Kind { IDENT, NUMBER, STRING, REGEX, LBRACE, RBRACE, LPAREN, RPAREN, COMMA, EOF }

    record Token(Kind kind, String text, int line) {
        boolean is(Kind k) {
            return kind == k;
        }

        boolean isWord(String word) {
            return kind == Kind.IDENT && text.equalsIgnoreCase(word);
        }

        @Override
        public String toString() {
            return kind == Kind.EOF ? "end of input" : "'" + text + "'";
        }
    }

    private final String src;
    private int pos;
    private int line = 1;

    private JdlLexer(String src) {
        this.src = src == null ? "" : src;
    }

    static List<Token> tokenize(String src) {
        return new JdlLexer(src).run();
    }

    private List<Token> run() {
        List<Token> tokens = new ArrayList<>();
        while (true) {
            skipWhitespaceAndComments();
            if (pos >= src.length()) {
                tokens.add(new Token(Kind.EOF, "", line));
                return tokens;
            }
            char c = src.charAt(pos);
            int startLine = line;
            switch (c) {
                case '{' -> tokens.add(single(Kind.LBRACE, c));
                case '}' -> tokens.add(single(Kind.RBRACE, c));
                case '(' -> tokens.add(single(Kind.LPAREN, c));
                case ')' -> tokens.add(single(Kind.RPAREN, c));
                case ',' -> tokens.add(single(Kind.COMMA, c));
                case '"', '\'' -> tokens.add(new Token(Kind.STRING, quoted(c), startLine));
                case '/' -> tokens.add(new Token(Kind.REGEX, quoted('/'), startLine));
                default -> {
                    if (Character.isDigit(c) || (c == '-' && pos + 1 < src.length()
                            && Character.isDigit(src.charAt(pos + 1)))) {
                        tokens.add(new Token(Kind.NUMBER, number(), startLine));
                    } else if (Character.isJavaIdentifierStart(c)) {
                        int start = pos;
                        while (pos < src.length() && Character.isJavaIdentifierPart(src.charAt(pos))) {
                            pos++;
                        }
                        tokens.add(new Token(Kind.IDENT, src.substring(start, pos), startLine));
                    } else {
                        throw new JdlParseException(line, "unexpected character '" + c + "'");
                    }
                }
            }
        }
    }

    private Token single(Kind kind, char c) {
        pos++;
        return new Token(kind, String.valueOf(c), line);
    }

    private String number() {
        int start = pos;
        if (src.charAt(pos) == '-') {
            pos++;
        }
        while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) {
            pos++;
        }
        return src.substring(start, pos);
    }

    /** Reads a literal delimited by quote; a backslash escapes the delimiter (and is kept for regexes). */
    private String quoted(char quote) {
        int startLine = line;
        pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == '\\' && pos + 1 < src.length()) {
                char next = src.charAt(pos + 1);
                if (next == quote) {
                    if (quote != '/') {
                        sb.append(next);
                    } else {
                        sb.append('/');
                    }
                } else {
                    sb.append(c).append(next);
                }
                pos += 2;
                continue;
            }
            if (c == quote) {
                pos++;
                return sb.toString();
            }
            if (c == '\n') {
                line++;
            }
            sb.append(c);
            pos++;
        }
        throw new JdlParseException(startLine, "unterminated " + (quote == '/' ? "regular expression" : "string"));
    }

    private void skipWhitespaceAndComments() {
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == '\n') {
                line++;
                pos++;
            } else if (Character.isWhitespace(c)) {
                pos++;
            } else if (src.startsWith("//", pos)) {
                while (pos < src.length() && src.charAt(pos) != '\n') {
                    pos++;
                }
            } else if (src.startsWith("/*", pos)) {
                int end = src.indexOf("*/", pos + 2);
                if (end < 0) {
                    throw new JdlParseException(line, "unterminated comment");
                }
                for (int i = pos; i < end; i++) {
                    if (src.charAt(i) == '\n') {
                        line++;
                    }
                }
                pos = end + 2;
            } else {
                return;
            }
        }
    }
}
