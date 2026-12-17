package dev.frerot.moneylog.report;

import java.awt.print.PrinterException;
import java.text.MessageFormat;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public final class ReportPrinter {

    private ReportPrinter() {
    }

    public static boolean print(Report report) throws PrinterException {
        String[] names = report.columns().stream().map(Report.Column::name).toArray(String[]::new);
        DefaultTableModel model = new DefaultTableModel(names, 0);
        for (Object[] row : report.rows()) {
            model.addRow(display(report, row));
        }
        if (report.totals() != null) {
            model.addRow(display(report, report.totals()));
        }
        JTable table = new JTable(model);
        table.setRowHeight(22);
        table.setSize(table.getPreferredSize());
        table.getTableHeader().setSize(table.getTableHeader().getPreferredSize());
        MessageFormat header = new MessageFormat("Money Log - " + escape(report.title()) + " (" + escape(report.period()) + ")");
        MessageFormat footer = new MessageFormat("Page {0}");
        return table.print(JTable.PrintMode.FIT_WIDTH, header, footer, true, null, true);
    }

    private static Object[] display(Report report, Object[] row) {
        Object[] cells = new Object[row.length];
        for (int i = 0; i < row.length; i++) {
            cells[i] = ReportFormat.display(row[i], report.columns().get(i).kind());
        }
        return cells;
    }

    private static String escape(String text) {
        return text.replace("'", "''").replace("{", "'{'").replace("}", "'}'");
    }
}
