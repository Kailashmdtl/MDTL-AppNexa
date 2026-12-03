package com.mdtl.appforge.template.service.jdl;

import com.mdtl.appforge.template.exception.InvalidModelException;

/** Syntax or reference error in JDL text; the message starts with "Line n:". */
public class JdlParseException extends InvalidModelException {

    private final int line;

    public JdlParseException(int line, String message) {
        super("Line " + line + ": " + message);
        this.line = line;
    }

    public int getLine() {
        return line;
    }
}
