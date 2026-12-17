package dev.frerot.moneylog.view.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.swing.FontIcon;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.util.Theme;

public final class Ui {

    private Ui() {
    }

    public static JLabel label(String text, int style, float size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    public static JLabel title(String text) {
        return label(text, Font.BOLD, 24f, Theme.TEXT);
    }

    public static JLabel heading(String text) {
        return label(text, Font.BOLD, 15f, Theme.TEXT);
    }

    public static JLabel muted(String text) {
        return label(text, Font.PLAIN, 13f, Theme.MUTED);
    }

    public static JLabel hint(String text) {
        return muted("<html><body style='width:200px'>" + text + "</body></html>");
    }

    public static JLabel fieldLabel(String text) {
        return label(text, Font.BOLD, 12.5f, Theme.TEXT);
    }

    public static JLabel sectionLabel(String text) {
        JLabel label = label(text.toUpperCase(), Font.BOLD, 10.5f, Theme.MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        return label;
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.font(Font.BOLD, 13.5f));
        button.putClientProperty(FlatClientProperties.STYLE,
                "arc:12; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:9,18,9,18;"
                        + "background:#2E9178; foreground:#FFFFFF; hoverBackground:#28836C; pressedBackground:#237561;"
                        + "disabledBackground:#A9D6CA; disabledText:#FFFFFF");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.font(Font.BOLD, 13f));
        button.putClientProperty(FlatClientProperties.STYLE,
                "arc:12; focusWidth:0; innerFocusWidth:0; margin:8,16,8,16;"
                        + "background:#FFFFFF; foreground:#1E1E2A; borderColor:#E3E3EC; hoverBackground:#F7F7FB");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton dangerButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.font(Font.BOLD, 13f));
        button.putClientProperty(FlatClientProperties.STYLE,
                "arc:12; focusWidth:0; innerFocusWidth:0; margin:8,16,8,16;"
                        + "background:#FFFFFF; foreground:#E5484D; borderColor:#F6C9CB; hoverBackground:#FDF1F1");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.font(Font.BOLD, 13f));
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        button.putClientProperty(FlatClientProperties.STYLE,
                "foreground:#2E9178; hoverBackground:null; pressedBackground:null; margin:0,2,0,2; focusWidth:0");
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static FontIcon icon(Ikon ikon, int size, Color color) {
        return FontIcon.of(ikon, size, color);
    }

    private static final String FIELD_STYLE = "arc:12; background:#F4F6F5; borderColor:#F4F6F5; focusedBorderColor:#2E9178; focusWidth:0; innerFocusWidth:0; margin:6,12,6,12";

    public static JTextField textField(String placeholder) {
        JTextField field = new JTextField();
        styleField(field, placeholder);
        return field;
    }

    public static JTextField textField(String placeholder, Ikon ikon) {
        JTextField field = textField(placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, boxed(ikon));
        return field;
    }

    public static JPasswordField passwordField(String placeholder) {
        JPasswordField field = new JPasswordField();
        styleField(field, placeholder);
        field.putClientProperty(FlatClientProperties.STYLE, FIELD_STYLE + "; showRevealButton:true");
        return field;
    }

    public static JPasswordField passwordField(String placeholder, Ikon ikon) {
        JPasswordField field = passwordField(placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, boxed(ikon));
        return field;
    }

    public static void withIcon(AbstractButton button, Ikon ikon, Color color) {
        button.setIcon(icon(ikon, 17, color));
        button.setIconTextGap(8);
    }

    public static void styleField(JComponent field, String placeholder) {
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.putClientProperty(FlatClientProperties.STYLE, FIELD_STYLE);
        field.setFont(Theme.font(Font.PLAIN, 13.5f));
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 46));
    }

    private static final String COMBO_STYLE = "arc:12; focusWidth:0; innerFocusWidth:0; background:#F4F6F5;"
            + "buttonBackground:#F4F6F5; buttonEditableBackground:#F4F6F5; buttonSeparatorWidth:0;"
            + "borderColor:#F4F6F5; focusedBorderColor:#2E9178; buttonArrowColor:#8B8B9E; popupBackground:#FFFFFF;"
            + "disabledBackground:#F4F6F5; disabledBorderColor:#F4F6F5";

    public static <T> JComboBox<T> combo() {
        JComboBox<T> combo = new JComboBox<>();
        combo.putClientProperty(FlatClientProperties.STYLE, COMBO_STYLE);
        combo.setFont(Theme.font(Font.PLAIN, 13.5f));
        combo.setPreferredSize(new Dimension(80, 46));
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return combo;
    }

    @SafeVarargs
    public static <T> JComboBox<T> combo(T... items) {
        JComboBox<T> combo = combo();
        for (T item : items) {
            combo.addItem(item);
        }
        return combo;
    }

    private static BoxedIcon boxed(Ikon ikon) {
        return new BoxedIcon(icon(ikon, 15, Theme.MUTED), 28);
    }

    public static JPanel field(String label, JComponent input) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(fieldLabel(label), BorderLayout.NORTH);
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    public static JPanel column(int gap, Component... items) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < items.length; i++) {
            c.gridy = i;
            c.insets = new Insets(i == 0 ? 0 : gap, 0, 0, 0);
            panel.add(items[i], c);
        }
        return panel;
    }

    public static JPanel row(int gap, Component... items) {
        JPanel panel = new JPanel(new GridLayout(1, items.length, gap, 0));
        panel.setOpaque(false);
        for (Component item : items) {
            panel.add(item);
        }
        return panel;
    }

    public static JPanel flow(int align, int gap, Component... items) {
        JPanel panel = new JPanel(new FlowLayout(align, gap, 0));
        panel.setOpaque(false);
        for (Component item : items) {
            panel.add(item);
        }
        return panel;
    }

    public static RoundedPanel card() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Theme.SURFACE, Theme.BORDER, 18);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        return card;
    }

    public static RoundedPanel pill(String text, Color foreground, Color background) {
        return pill(text, foreground, background, null);
    }

    public static RoundedPanel pill(String text, Color foreground, Color background, Ikon ikon) {
        RoundedPanel pill = new RoundedPanel(new BorderLayout(4, 0), background, null, 999);
        pill.setBorder(BorderFactory.createEmptyBorder(4, ikon == null ? 10 : 7, 4, 10));
        if (ikon != null) {
            pill.add(new JLabel(icon(ikon, 13, foreground)), BorderLayout.WEST);
        }
        pill.add(label(text, Font.BOLD, 11.5f, foreground), BorderLayout.CENTER);
        pill.setMaximumSize(pill.getPreferredSize());
        return pill;
    }

    public static JTable table(TableModel model) {
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        table.setBackground(Theme.SURFACE);
        table.setFont(Theme.font(Font.PLAIN, 13f));
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12f));
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoCreateRowSorter(true);
        table.setDefaultRenderer(Object.class, padded(SwingConstants.LEFT));
        TableCellRenderer header = table.getTableHeader().getDefaultRenderer();
        table.getTableHeader().setDefaultRenderer((t, value, selected, focused, row, column) -> {
            Component component = header.getTableCellRendererComponent(t, value, selected, focused, row, column);
            if (component instanceof JLabel label) {
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                        BorderFactory.createEmptyBorder(0, 14, 0, 14)));
                TableCellRenderer cell = t.getColumnModel().getColumn(column).getCellRenderer();
                label.setHorizontalAlignment(cell instanceof DefaultTableCellRenderer d
                        ? d.getHorizontalAlignment()
                        : SwingConstants.LEFT);
            }
            return component;
        });
        return table;
    }

    public static DefaultTableCellRenderer padded(int alignment) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row,
                        column);
                label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                return label;
            }
        };
        renderer.setHorizontalAlignment(alignment);
        return renderer;
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JPanel spaced(Component component, int top) {
        JPanel wrapper = transparent(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(top, 0, 0, 0));
        wrapper.add(component);
        return wrapper;
    }
}
