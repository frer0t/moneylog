package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.controller.ReportController;
import dev.frerot.moneylog.controller.ReportController.Format;
import dev.frerot.moneylog.controller.ReportController.Params;
import dev.frerot.moneylog.controller.ReportController.ReportType;
import dev.frerot.moneylog.dto.AccountDto;
import dev.frerot.moneylog.dto.CategoryDto;
import dev.frerot.moneylog.enums.TransactionType;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.report.Report;
import dev.frerot.moneylog.report.ReportFormat;
import dev.frerot.moneylog.report.ReportPrinter;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.BoxedIcon;
import dev.frerot.moneylog.view.component.DatePicker;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.Ui;

public class ReportFrame extends AppFrame {

    private static final Color PILL_GRAY = new Color(0xF1F1F5);
    private static final String PRIMARY_STYLE = "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0;"
            + "margin:9,16,9,12; background:#2E9178; foreground:#FFFFFF; hoverBackground:#237561;"
            + "pressedBackground:#237561";

    private final ReportController controller = new ReportController();

    private final DatePicker from = new DatePicker("From date", true, DatePicker.Look.FIELD);
    private final DatePicker to = new DatePicker("To date", true, DatePicker.Look.FIELD);
    private final JComboBox<Option<Long>> account = Ui.combo();
    private final JComboBox<Option<Long>> category = Ui.combo();
    private final JComboBox<Integer> year = Ui.combo();
    private final JComboBox<Option<Integer>> month = Ui.combo();
    private final JComboBox<Option<TransactionType>> kind = Ui.combo();

    private final JPanel tiles = Ui.transparent(new GridBagLayout());
    private final JLabel title = Ui.label("", Font.BOLD, 18f, Theme.TEXT);
    private final JLabel description = Ui.muted("");
    private final JPanel params = Ui.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final JPanel highlights = new JPanel(new GridLayout(1, 0, 10, 0));
    private final ReportTableModel model = new ReportTableModel();
    private final JTable table = Ui.table(model);
    private final JLabel status = Ui.muted("");

    private final List<JButton> exports = new ArrayList<>();
    private ReportType type = ReportType.STATEMENT;
    private Report report;
    private boolean populating;
    private int request;

    public ReportFrame() {
        super(Page.REPORTS, "Reports", "Generate, print and export your money reports");
        LocalDate today = LocalDate.now();
        from.setMax(today);
        to.setMax(today);
        from.setDate(today.withDayOfMonth(1));
        to.setDate(today);
        to.setMin(from.getDate());
        from.onChange(() -> {
            to.setMin(from.getDate());
            generate();
        });
        to.onChange(() -> {
            from.setMax(to.getDate() == null ? LocalDate.now() : to.getDate());
            generate();
        });

        account.addItem(new Option<>(null, "All accounts"));
        category.addItem(new Option<>(null, "All categories"));
        for (int y = today.getYear(); y >= today.getYear() - 4; y--) {
            year.addItem(y);
        }
        for (Month m : Month.values()) {
            month.addItem(new Option<>(m.getValue(), m.getDisplayName(TextStyle.FULL, Locale.ENGLISH)));
        }
        select(month, today.getMonthValue());
        kind.addItem(new Option<>(TransactionType.expense, "Spending"));
        kind.addItem(new Option<>(TransactionType.income, "Income"));
        for (JComboBox<?> combo : List.of(account, category, year, month, kind)) {
            combo.addActionListener(e -> {
                if (!populating) {
                    generate();
                }
            });
        }

        setHeaderAction(exportBar());
        setContent(body());
        buildTiles();
        showType(ReportType.STATEMENT);
        Async.run(this, controller::options, this::fillOptions);
    }

    private JComponent exportBar() {
        JButton button = new JButton();
        button.setLayout(new BorderLayout(8, 0));
        JLabel label = Ui.label("Export", Font.BOLD, 13f, Color.WHITE);
        label.setIcon(Ui.icon(RemixiconAL.DOWNLOAD_2_LINE, 16, Color.WHITE));
        label.setIconTextGap(8);
        button.add(label, BorderLayout.CENTER);
        button.add(new JLabel(Ui.icon(RemixiconAL.ARROW_DOWN_S_LINE, 16, Color.WHITE)), BorderLayout.EAST);
        button.putClientProperty(FlatClientProperties.STYLE, PRIMARY_STYLE);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Download this report");
        button.setEnabled(false);
        button.addActionListener(e -> {
            JPopupMenu menu = exportMenu(button);
            menu.show(button, button.getWidth() - menu.getPreferredSize().width, button.getHeight() + 6);
        });
        exports.add(button);

        JButton print = new JButton("Print", Ui.icon(RemixiconMZ.PRINTER_LINE, 16, Theme.TEXT));
        print.setIconTextGap(8);
        print.setFont(Theme.font(Font.BOLD, 13f));
        print.putClientProperty(FlatClientProperties.STYLE, "arc:999; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:9,16,9,16; background:#FFFFFF; foreground:#1E1E2A;"
                + "hoverBackground:#F1F1F5; pressedBackground:#E8E8EF");
        print.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        print.setToolTipText("Print this report");
        print.setEnabled(false);
        print.addActionListener(e -> print());
        exports.add(print);
        return Ui.flow(FlowLayout.RIGHT, 8, print, button);
    }

    private JPopupMenu exportMenu(JButton source) {
        JPopupMenu menu = new JPopupMenu();
        menu.add(menuItem("PDF document", "Branded report to share or keep", RemixiconAL.FILE_PDF_LINE,
                () -> export(Format.PDF, source)));
        menu.add(menuItem("Excel workbook", "Formatted sheet you can analyse", RemixiconAL.FILE_EXCEL_2_LINE,
                () -> export(Format.EXCEL, source)));
        menu.add(menuItem("CSV file", "Plain data for any spreadsheet app", RemixiconAL.FILE_TEXT_LINE,
                () -> export(Format.CSV, source)));
        return menu;
    }

    private static JMenuItem menuItem(String title, String detail, Ikon icon, Runnable action) {
        JMenuItem item = new JMenuItem("<html><b>" + title + "</b><br><span style='color:#8B8B9E'>" + detail
                + "</span></html>", new BoxedIcon(Ui.icon(icon, 16, Theme.TEXT), 34, PILL_GRAY));
        item.setFont(Theme.font(Font.PLAIN, 12.5f));
        item.setIconTextGap(12);
        item.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 18));
        item.addActionListener(e -> action.run());
        return item;
    }

    private JComponent body() {
        RoundedPanel list = new RoundedPanel(new BorderLayout(0, 12), Theme.SURFACE, null, 22);
        list.setBorder(BorderFactory.createEmptyBorder(18, 14, 14, 14));
        list.setPreferredSize(new Dimension(290, 0));
        JLabel heading = Ui.sectionLabel("Choose a report");
        heading.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        list.add(heading, BorderLayout.NORTH);
        list.add(tiles, BorderLayout.CENTER);

        RoundedPanel main = new RoundedPanel(new BorderLayout(0, 14), Theme.SURFACE, null, 22);
        main.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        JPanel top = Ui.transparent(new BorderLayout(0, 14));
        top.add(Ui.column(4, title, description), BorderLayout.NORTH);
        top.add(params, BorderLayout.CENTER);
        main.add(top, BorderLayout.NORTH);

        highlights.setOpaque(false);
        table.setAutoCreateRowSorter(false);
        table.setRowSelectionAllowed(false);
        table.setFocusable(false);
        JPanel center = Ui.transparent(new BorderLayout(0, 14));
        center.add(highlights, BorderLayout.NORTH);
        JScrollPane scroll = Ui.scroll(table);
        center.add(scroll, BorderLayout.CENTER);
        main.add(center, BorderLayout.CENTER);
        main.add(status, BorderLayout.SOUTH);

        JPanel body = Ui.transparent(new BorderLayout(16, 0));
        body.add(list, BorderLayout.WEST);
        body.add(main, BorderLayout.CENTER);
        return body;
    }

    private void buildTiles() {
        tiles.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;
        for (ReportType t : ReportType.values()) {
            if (t.adminOnly() && !Session.isAdmin()) {
                continue;
            }
            c.gridy = row;
            c.insets = new Insets(row == 0 ? 0 : 6, 0, 0, 0);
            tiles.add(tile(t), c);
            row++;
        }
        c.gridy = row;
        c.weighty = 1;
        tiles.add(Box.createGlue(), c);
        tiles.revalidate();
        tiles.repaint();
    }

    private JComponent tile(ReportType t) {
        boolean selected = t == type;
        JButton button = new JButton();
        button.setLayout(new BorderLayout(12, 0));
        button.putClientProperty(FlatClientProperties.STYLE, "arc:16; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:10,10,10,10;" + (selected
                        ? "background:#E7F4F0; hoverBackground:#E7F4F0; pressedBackground:#DCEFE8"
                        : "background:#FFFFFF; hoverBackground:#F6F6F8; pressedBackground:#F1F1F5"));
        button.add(new JLabel(new BoxedIcon(Ui.icon(t.icon(), 17, selected ? Color.WHITE : Theme.TEXT), 38,
                selected ? Theme.PRIMARY : PILL_GRAY)), BorderLayout.WEST);
        button.add(Ui.column(2, Ui.label(t.label(), Font.BOLD, 13.5f, selected ? Theme.PRIMARY_DARK : Theme.TEXT),
                Ui.label("<html>" + t.description() + "</html>", Font.PLAIN, 11.5f, Theme.MUTED)),
                BorderLayout.CENTER);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> showType(t));
        return button;
    }

    private void showType(ReportType t) {
        type = t;
        buildTiles();
        title.setText(t.label());
        description.setText(t.description());
        params.removeAll();
        switch (t) {
            case STATEMENT -> addParams(field("From", from), field("To", to), field("Account", account),
                    field("Category", category));
            case MONTHLY -> addParams(field("Year", year));
            case CATEGORY -> addParams(field("Show", kind), field("From", from), field("To", to));
            case BUDGET -> addParams(field("Month", month), field("Year", year));
            case USERS -> addParams(Ui.hint("Every account on Money Log with its role, status and activity."));
        }
        params.revalidate();
        params.repaint();
        generate();
    }

    private static JComponent field(String label, JComponent input) {
        input.setPreferredSize(new Dimension(170, 44));
        return Ui.field(label, input);
    }

    private void addParams(JComponent... items) {
        for (int i = 0; i < items.length; i++) {
            if (i > 0) {
                params.add(Box.createHorizontalStrut(10));
            }
            params.add(items[i]);
        }
    }

    private void fillOptions(ReportController.Options options) {
        populating = true;
        for (AccountDto a : options.accounts()) {
            account.addItem(new Option<>(a.id(), a.name()));
        }
        for (CategoryDto c : options.categories()) {
            category.addItem(new Option<>(c.id(), c.name()));
        }
        populating = false;
    }

    private Params params() {
        Integer selectedYear = (Integer) year.getSelectedItem();
        int y = selectedYear == null ? LocalDate.now().getYear() : selectedYear;
        Integer m = value(month);
        return new Params(type, from.getDate(), to.getDate(), value(account), value(category), y,
                YearMonth.of(y, m == null ? 1 : m), value(kind));
    }

    private void generate() {
        Params p = params();
        try {
            controller.validate(p);
        } catch (ValidationException e) {
            Dialogs.warning(this, e.getMessage());
            return;
        }
        status.setText("Generating...");
        exports.forEach(b -> b.setEnabled(false));
        int ticket = ++request;
        Async.run(this, () -> controller.build(p), generated -> {
            if (ticket == request) {
                show(generated);
            }
        }, e -> {
            if (ticket == request) {
                status.setText("");
                Dialogs.error(this, e);
            }
        });
    }

    private void show(Report generated) {
        report = generated;
        description.setText(type.description() + "  ·  " + generated.period());
        highlights.removeAll();
        for (Report.Highlight h : generated.highlights()) {
            RoundedPanel box = new RoundedPanel(new BorderLayout(0, 4), Theme.BACKGROUND, null, 16);
            box.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            box.add(Ui.label(h.label(), Font.PLAIN, 11.5f, Theme.MUTED), BorderLayout.NORTH);
            box.add(Ui.label(h.value(), Font.BOLD, 15f, Theme.TEXT), BorderLayout.CENTER);
            highlights.add(box);
        }
        highlights.revalidate();
        highlights.repaint();
        model.setReport(generated);
        for (int i = 0; i < generated.columns().size(); i++) {
            Report.Column column = generated.columns().get(i);
            table.getColumnModel().getColumn(i).setPreferredWidth(Math.round(column.weight() * 100));
            table.getColumnModel().getColumn(i).setCellRenderer(
                    new CellRenderer(column.numeric() ? SwingConstants.RIGHT : SwingConstants.LEFT));
        }
        int count = generated.rows().size();
        status.setText(count + (count == 1 ? " row" : " rows") + "  ·  Generated " + ReportFormat.stamp());
        exports.forEach(b -> b.setEnabled(true));
    }

    private static <T> T value(JComboBox<Option<T>> combo) {
        int index = combo.getSelectedIndex();
        return index < 0 ? null : combo.getItemAt(index).value();
    }

    private static <T> void select(JComboBox<Option<T>> combo, T value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (Objects.equals(combo.getItemAt(i).value(), value)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void print() {
        if (report == null) {
            return;
        }
        try {
            ReportPrinter.print(report);
        } catch (Exception e) {
            Dialogs.error(this, e);
        }
    }

    private void export(Format format, JButton source) {
        if (report == null) {
            return;
        }
        Report current = report;
        JFileChooser chooser = new JFileChooser();
        File folder = new File(System.getProperty("user.home"), "Documents");
        chooser.setCurrentDirectory(folder.isDirectory() ? folder : new File(System.getProperty("user.home")));
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), controller.fileName(current, format)));
        chooser.setFileFilter(new FileNameExtensionFilter(format.name() + " file (*." + format.extension() + ")",
                format.extension()));
        chooser.setDialogTitle("Save " + current.title());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File chosen = chooser.getSelectedFile();
        if (!chosen.getName().toLowerCase(Locale.ENGLISH).endsWith("." + format.extension())) {
            chosen = new File(chosen.getParentFile(), chosen.getName() + "." + format.extension());
        }
        if (chosen.exists() && !Dialogs.confirm(this, chosen.getName() + " already exists.\nReplace it?")) {
            return;
        }
        Path file = chosen.toPath();
        Async.run(source, () -> {
            controller.export(current, format, file);
            return file;
        }, saved -> {
            if (Dialogs.confirm(this, current.title() + " saved to\n" + saved + "\n\nOpen it now?")) {
                try {
                    Desktop.getDesktop().open(saved.toFile());
                } catch (Exception e) {
                    Dialogs.error(this, e);
                }
            }
        });
    }

    private static final class ReportTableModel extends AbstractTableModel {

        private Report report;

        void setReport(Report report) {
            this.report = report;
            fireTableStructureChanged();
        }

        boolean isTotal(int row) {
            return report != null && report.totals() != null && row == report.rows().size();
        }

        Report.Column column(int index) {
            return report.columns().get(index);
        }

        @Override
        public int getRowCount() {
            return report == null ? 0 : report.rows().size() + (report.totals() == null ? 0 : 1);
        }

        @Override
        public int getColumnCount() {
            return report == null ? 0 : report.columns().size();
        }

        @Override
        public String getColumnName(int column) {
            return report.columns().get(column).name();
        }

        @Override
        public Object getValueAt(int row, int column) {
            return isTotal(row) ? report.totals()[column] : report.rows().get(row)[column];
        }
    }

    private final class CellRenderer extends DefaultTableCellRenderer {

        CellRenderer(int alignment) {
            setHorizontalAlignment(alignment);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused,
                int row, int column) {
            Report.Column col = model.column(column);
            JLabel label = (JLabel) super.getTableCellRendererComponent(t, ReportFormat.display(value, col.kind()),
                    false, false, row, column);
            boolean total = model.isTotal(row);
            label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            label.setFont(Theme.font(total ? Font.BOLD : Font.PLAIN, 13f));
            label.setBackground(total ? Theme.PRIMARY_SOFT : Theme.SURFACE);
            Color color = Theme.TEXT;
            if (col.kind() == Report.Kind.SIGNED_MONEY && value instanceof BigDecimal amount) {
                color = amount.signum() < 0 ? Theme.DANGER : Theme.INCOME;
            } else if ("Over budget".equals(value)) {
                color = Theme.DANGER;
            } else if ("Near limit".equals(value)) {
                color = Theme.WARNING;
            }
            label.setForeground(color);
            return label;
        }
    }
}
