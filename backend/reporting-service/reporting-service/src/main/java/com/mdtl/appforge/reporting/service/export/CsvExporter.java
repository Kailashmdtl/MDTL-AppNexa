package com.mdtl.appforge.reporting.service.export;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Hand-written RFC 4180 CSV: CRLF line ends, fields with comma, quote, CR or LF are quoted and quotes doubled.
 * Formula-injection guard: a cell starting with = + - @ (or tab / CR) gets a leading apostrophe.
 * Output starts with a UTF-8 BOM so Excel detects the encoding.
 */
@Component
public class CsvExporter {

    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    public byte[] export(TableView table) {
        StringBuilder sb = new StringBuilder();
        line(sb, table.header());
        for (TableView.Row r : table.rows()) {
            line(sb, r.cells());
        }
        byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[BOM.length + body.length];
        System.arraycopy(BOM, 0, out, 0, BOM.length);
        System.arraycopy(body, 0, out, BOM.length, body.length);
        return out;
    }

    private static void line(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells.get(i)));
        }
        sb.append("\r\n");
    }

    public static String escape(String value) {
        String v = guard(value == null ? "" : value);
        boolean quote = v.indexOf(',') >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0;
        return quote ? '"' + v.replace("\"", "\"\"") + '"' : v;
    }

    /** Prefixes values a spreadsheet would evaluate as a formula. Plain negative numbers are left intact. */
    public static String guard(String v) {
        if (v.isEmpty()) {
            return v;
        }
        char c = v.charAt(0);
        boolean risky = c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r';
        if (risky && (c == '-' || c == '+') && isPlainNumber(v)) {
            return v;
        }
        return risky ? "'" + v : v;
    }

    private static boolean isPlainNumber(String v) {
        return v.matches("[+-]?[0-9][0-9,]*(\\.[0-9]+)?");
    }
}
