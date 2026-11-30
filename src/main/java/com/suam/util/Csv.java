package com.suam.util;

import java.util.List;

/**
 * Minimal RFC 4180 CSV writer with spreadsheet-formula protection: a cell that starts with
 * = + - @ (or tab / CR) is prefixed with an apostrophe so Excel won't execute it
 * (CSV injection — e.g. a customer named "=HYPERLINK(…)").
 */
public final class Csv {

    private Csv() {
    }

    public static String row(List<?> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(cell(cells.get(i)));
        }
        return sb.append("\r\n").toString();
    }

    static String cell(Object value) {
        if (value == null) return "";
        String s = value.toString();
        boolean numeric = value instanceof Number;
        if (!numeric && !s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
