package dev.frerot.moneylog.report;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CsvExporter {

    private CsvExporter() {
    }

    public static void export(Report report, Path file) throws IOException {
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write('\uFEFF');
            List<String> header = new ArrayList<>();
            report.columns().forEach(c -> header.add(c.name()));
            line(out, header);
            for (Object[] row : report.rows()) {
                line(out, cells(report, row));
            }
            if (report.totals() != null) {
                line(out, cells(report, report.totals()));
            }
        }
    }

    private static List<String> cells(Report report, Object[] row) {
        List<String> cells = new ArrayList<>();
        for (int i = 0; i < report.columns().size(); i++) {
            cells.add(ReportFormat.raw(row[i], report.columns().get(i).kind()));
        }
        return cells;
    }

    private static void line(Writer out, List<String> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.write(',');
            }
            out.write(quote(cells.get(i)));
        }
        out.write("\r\n");
    }

    private static String quote(String value) {
        String safe = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 && !value.matches("-?\\d+(\\.\\d+)?")
                ? "'" + value
                : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
