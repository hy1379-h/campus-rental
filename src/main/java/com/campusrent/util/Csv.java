package com.campusrent.util;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.servlet.http.HttpServletResponse;

public final class Csv {

    private Csv() {
    }

    public static void write(HttpServletResponse resp, String fileName,
                             String[] header, List<String[]> rows) throws Exception {
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        resp.setHeader("Cache-Control", "no-store");
        OutputStream out = resp.getOutputStream();
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        PrintWriter writer = new PrintWriter(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8));
        writer.println(join(header));
        if (rows != null) {
            for (String[] row : rows) {
                writer.println(join(row));
            }
        }
        writer.flush();
    }

    private static String join(String[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells[i]));
        }
        return sb.toString();
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needQuote = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        String s = value.replace("\"", "\"\"");
        return needQuote ? "\"" + s + "\"" : s;
    }

    public static String yuan(int cents) {
        return String.format("%.2f", cents / 100.0);
    }
}
