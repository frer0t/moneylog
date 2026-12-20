package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.BoxedIcon;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.ScrollablePanel;
import dev.frerot.moneylog.view.component.Ui;

public abstract class CrudFrame<T> extends AppFrame {

    public enum Kind {
        TEXT, ICON_TEXT, MONEY, SIGNED_MONEY, DATE, MONTH, STATUS
    }

    public record IconText(Ikon icon, String text) implements Comparable<IconText> {

        @Override
        public int compareTo(IconText other) {
            return text.compareToIgnoreCase(other.text);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    public record Column(String name, int width, Kind kind) {
    }

    public record Status(String text, Color foreground, Color background) implements Comparable<Status> {

        @Override
        public int compareTo(Status other) {
            return text.compareTo(other.text);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    protected final JTextField search = Ui.textField("Search", RemixiconMZ.SEARCH_LINE);
    protected final JButton addButton = Ui.primaryButton("Add");
    protected final JButton updateButton = Ui.primaryButton("Update");
    protected final JButton deleteButton = Ui.dangerButton("Delete");
    protected final JButton clearButton = Ui.secondaryButton("Clear");

    private final String noun;
    private final JLabel formTitle = Ui.heading("");
    private final JLabel formSubtitle = Ui.muted("");
    private final JLabel countLabel = Ui.muted("");
    private final List<T> visible = new ArrayList<>();
    private List<T> items = new ArrayList<>();
    private DefaultTableModel model;
    private JTable table;
    private T selected;

    protected CrudFrame(Page page, String title, String subtitle, String noun) {
        super(page, title, subtitle);
        this.noun = noun;
    }

    protected abstract Column[] columns();

    protected abstract Object[] row(T item);

    protected abstract Async.Call<List<T>> fetchCall() throws ValidationException;

    protected abstract JComponent form();

    protected abstract void fill(T item);

    protected abstract void resetForm();

    protected abstract Async.Call<?> saveCall(T existing) throws ValidationException;

    protected abstract Async.Call<?> deleteCall(T item);

    protected abstract String describe(T item);

    protected boolean editable() {
        return true;
    }

    protected boolean canCreate() {
        return true;
    }

    protected boolean canEdit(T item) {
        return true;
    }

    protected boolean canDelete() {
        return true;
    }

    protected JComponent filters() {
        return null;
    }

    protected String readOnlyMessage() {
        return "";
    }

    protected void loaded() {
    }

    protected boolean handleSaveError(Exception error, T existing, JButton source) {
        return false;
    }

    protected final List<T> items() {
        return items;
    }

    protected final void start() {
        Column[] columns = columns();
        String[] names = new String[columns.length];
        for (int i = 0; i < columns.length; i++) {
            names[i] = columns[i].name();
        }
        model = new DefaultTableModel(names, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                for (int row = 0; row < getRowCount(); row++) {
                    Object value = getValueAt(row, column);
                    if (value != null) {
                        return value.getClass();
                    }
                }
                return Object.class;
            }
        };
        table = Ui.table(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        for (int i = 0; i < columns.length; i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(columns[i].width());
            column.setCellRenderer(renderer(columns[i].kind()));
        }
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelect();
            }
        });

        search.setPreferredSize(new Dimension(260, 46));
        onShell(search);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        JPanel first = Ui.transparent(new BorderLayout(12, 0));
        first.add(search, BorderLayout.WEST);
        JPanel count = Ui.transparent(new GridBagLayout());
        count.add(countLabel);
        first.add(count, BorderLayout.EAST);
        JComponent extra = filters();
        JComponent toolbar = first;
        if (extra != null) {
            JPanel second = Ui.transparent(new BorderLayout());
            second.add(extra, BorderLayout.WEST);
            toolbar = Ui.column(10, first, second);
        }

        JScrollPane scroll = Ui.scroll(table);
        JPanel corner = new JPanel();
        corner.setBackground(Theme.SURFACE);
        scroll.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(), Theme.SURFACE, null, 20);
        tableCard.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tableCard.add(scroll);

        JPanel center = Ui.transparent(new BorderLayout(0, 14));
        center.add(toolbar, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);

        JPanel root = Ui.transparent(new BorderLayout(20, 0));
        root.add(center, BorderLayout.CENTER);
        root.add(editable() ? formCard() : readOnlyCard(), BorderLayout.EAST);
        setContent(root);

        addButton.addActionListener(e -> save(null, addButton));
        updateButton.addActionListener(e -> {
            if (selected != null) {
                save(selected, updateButton);
            }
        });
        deleteButton.addActionListener(e -> delete());
        clearButton.addActionListener(e -> clear());
        clear();
        refresh();
    }

    private static RoundedPanel card() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Theme.SURFACE, null, 20);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        return card;
    }

    protected static <C extends JComponent> C onShell(C field) {
        String base = "arc:999; background:#FFFFFF; borderColor:#FFFFFF; focusedBorderColor:#2E9178;"
                + "focusWidth:0; innerFocusWidth:0";
        field.putClientProperty(FlatClientProperties.STYLE, field instanceof JComboBox
                ? base + "; buttonBackground:#FFFFFF; buttonEditableBackground:#FFFFFF; buttonSeparatorWidth:0;"
                        + "buttonArrowColor:#8B8B9E; popupBackground:#FFFFFF"
                : base + "; margin:6,14,6,14");
        return field;
    }

    private JComponent formCard() {
        RoundedPanel card = card();
        card.setPreferredSize(new Dimension(340, 0));
        card.add(Ui.column(4, formTitle, formSubtitle), BorderLayout.NORTH);

        ScrollablePanel body = new ScrollablePanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 4));
        body.add(form(), BorderLayout.NORTH);
        JScrollPane scroll = Ui.scroll(body);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);

        List<Component> buttons = new ArrayList<>();
        if (canCreate()) {
            buttons.add(Ui.row(10, addButton, updateButton));
        } else {
            buttons.add(Ui.row(10, updateButton));
        }
        buttons.add(canDelete() ? Ui.row(10, deleteButton, clearButton) : Ui.row(10, clearButton));
        card.add(Ui.column(10, buttons.toArray(new Component[0])), BorderLayout.SOUTH);
        return card;
    }

    private JComponent readOnlyCard() {
        RoundedPanel card = card();
        card.setPreferredSize(new Dimension(300, 0));
        JLabel icon = new JLabel(Ui.icon(RemixiconAL.LOCK_LINE, 22, Theme.PRIMARY));
        JLabel text = Ui.muted("<html>" + readOnlyMessage() + "</html>");
        card.add(Ui.column(10, Ui.heading("View only"), text, Ui.flow(FlowLayout.LEFT, 0, icon)),
                BorderLayout.NORTH);
        return card;
    }

    @Override
    protected void dataChanged() {
        refresh();
    }

    protected final void refresh() {
        Async.Call<List<T>> call;
        try {
            call = fetchCall();
        } catch (ValidationException e) {
            Dialogs.error(this, e);
            return;
        }
        countLabel.setText("Loading...");
        Async.run(table, call, list -> {
            items = new ArrayList<>(list);
            loaded();
            applyFilter();
        }, e -> {
            countLabel.setText("");
            Dialogs.error(this, e);
        });
    }

    private void applyFilter() {
        if (model == null) {
            return;
        }
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        T keep = selected;
        visible.clear();
        model.setRowCount(0);
        for (T item : items) {
            Object[] values = row(item);
            if (query.isEmpty() || matches(values, query)) {
                visible.add(item);
                model.addRow(values);
            }
        }
        countLabel.setText(visible.size() == items.size()
                ? items.size() + " " + plural(items.size())
                : visible.size() + " of " + items.size() + " " + plural(items.size()));
        int index = keep == null ? -1 : visible.indexOf(keep);
        if (index >= 0) {
            int view = table.convertRowIndexToView(index);
            table.setRowSelectionInterval(view, view);
        }
    }

    private String plural(int count) {
        if (count == 1) {
            return noun;
        }
        return noun.endsWith("y") ? noun.substring(0, noun.length() - 1) + "ies" : noun + "s";
    }

    private static boolean matches(Object[] values, String query) {
        for (Object value : values) {
            if (value != null && display(value).toLowerCase(Locale.ROOT).contains(query)) {
                return true;
            }
        }
        return false;
    }

    private static String display(Object value) {
        if (value instanceof BigDecimal amount) {
            return Formats.number(amount.abs());
        }
        if (value instanceof LocalDate date) {
            return Formats.date(date);
        }
        if (value instanceof YearMonth month) {
            return MONTH.format(month);
        }
        return String.valueOf(value);
    }

    private void onSelect() {
        int view = table.getSelectedRow();
        if (view < 0) {
            selected = null;
        } else {
            selected = visible.get(table.convertRowIndexToModel(view));
            fill(selected);
        }
        updateState();
    }

    private void updateState() {
        boolean editing = selected != null;
        addButton.setEnabled(!editing);
        updateButton.setEnabled(editing && canEdit(selected));
        deleteButton.setEnabled(editing);
        formTitle.setText(editing ? "Edit " + noun : canCreate() ? "New " + noun : "Details");
        formSubtitle.setText(editing ? describe(selected)
                : canCreate() ? "Fill in the details, then click Add." : "Select a row to see the details.");
    }

    protected final void clear() {
        if (table != null) {
            table.clearSelection();
        }
        selected = null;
        resetForm();
        updateState();
    }

    private void save(T existing, JButton source) {
        Async.Call<?> call;
        try {
            call = saveCall(existing);
        } catch (ValidationException e) {
            Dialogs.error(this, e);
            return;
        }
        run(call, source, existing == null ? " added." : " updated.", existing);
    }

    protected final void run(Async.Call<?> call, JButton source, String doneMessage, T existing) {
        Async.<Object>run(source, call::call, result -> {
            Dialogs.info(this, capitalized() + doneMessage);
            clear();
            refresh();
        }, e -> {
            if (!handleSaveError(e, existing, source)) {
                Dialogs.error(this, e);
            }
        });
    }

    private void delete() {
        T item = selected;
        if (item == null || !Dialogs.confirm(this, "Delete " + describe(item) + "?\nThis cannot be undone.")) {
            return;
        }
        Async.<Object>run(deleteButton, deleteCall(item)::call, result -> {
            Dialogs.info(this, capitalized() + " deleted.");
            clear();
            refresh();
        });
    }

    private String capitalized() {
        return Character.toUpperCase(noun.charAt(0)) + noun.substring(1);
    }

    private TableCellRenderer renderer(Kind kind) {
        return switch (kind) {
            case TEXT -> Ui.padded(SwingConstants.LEFT);
            case ICON_TEXT -> iconCell();
            case MONEY -> cell(SwingConstants.RIGHT, true, false);
            case SIGNED_MONEY -> cell(SwingConstants.RIGHT, true, true);
            case DATE, MONTH -> cell(SwingConstants.LEFT, false, false);
            case STATUS -> statusRenderer();
        };
    }

    private static DefaultTableCellRenderer cell(int alignment, boolean bold, boolean signed) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row,
                        column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                label.setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, 13f));
                label.setForeground(Theme.TEXT);
                if (value instanceof BigDecimal amount && signed) {
                    boolean income = amount.signum() > 0;
                    label.setText(Formats.signedMoney(amount.abs(), income));
                    label.setForeground(income ? Theme.INCOME : Theme.TEXT);
                } else if (value instanceof BigDecimal amount) {
                    label.setText((amount.signum() < 0 ? "- " : "") + Formats.money(amount.abs()));
                    label.setForeground(amount.signum() < 0 ? Theme.DANGER : Theme.TEXT);
                } else if (value instanceof LocalDate || value instanceof YearMonth) {
                    label.setText(display(value));
                }
                return label;
            }
        };
        renderer.setHorizontalAlignment(alignment);
        return renderer;
    }

    private static TableCellRenderer statusRenderer() {
        return (table, value, selected, focused, row, column) -> {
            JPanel cell = new JPanel(new GridBagLayout());
            cell.setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            if (value instanceof Status status) {
                GridBagConstraints c = new GridBagConstraints();
                c.anchor = GridBagConstraints.WEST;
                c.weightx = 1;
                c.insets = new Insets(0, 14, 0, 14);
                cell.add(Ui.pill(status.text(), status.foreground(), status.background()), c);
            }
            return cell;
        };
    }

    private static TableCellRenderer iconCell() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row,
                        column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                label.setIcon(value instanceof IconText item ? new BoxedIcon(Ui.icon(item.icon(), 15, Theme.TEXT), 30)
                        : null);
                label.setIconTextGap(12);
                return label;
            }
        };
    }

    protected static <V> V value(JComboBox<Option<V>> combo) {
        int index = combo.getSelectedIndex();
        return index < 0 ? null : combo.getItemAt(index).value();
    }

    protected static <V> void select(JComboBox<Option<V>> combo, V value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (Objects.equals(combo.getItemAt(i).value(), value)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        combo.setSelectedIndex(combo.getItemCount() > 0 ? 0 : -1);
    }

    protected static JPanel fields(Component... items) {
        return Ui.column(14, items);
    }
}
