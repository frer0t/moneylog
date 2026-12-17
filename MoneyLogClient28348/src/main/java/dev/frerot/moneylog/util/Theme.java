package dev.frerot.moneylog.util;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.util.Map;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

public final class Theme {

    public static final Color PRIMARY = new Color(0x7C5CFC);
    public static final Color PRIMARY_DARK = new Color(0x6646F0);
    public static final Color PRIMARY_SOFT = new Color(0xF1EDFF);
    public static final Color BACKGROUND = new Color(0xF4F4F8);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xEBEBF2);
    public static final Color TEXT = new Color(0x1E1E2A);
    public static final Color MUTED = new Color(0x8B8B9E);
    public static final Color INCOME = new Color(0x1FA971);
    public static final Color INCOME_SOFT = new Color(0xE6F6EF);
    public static final Color EXPENSE = new Color(0xF0805A);
    public static final Color EXPENSE_SOFT = new Color(0xFDEEE8);
    public static final Color WARNING = new Color(0xF2A93B);
    public static final Color WARNING_SOFT = new Color(0xFDF3E1);
    public static final Color DANGER = new Color(0xE5484D);
    public static final Color DANGER_SOFT = new Color(0xFCE9EA);

    private Theme() {
    }

    public static void install() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#7C5CFC"));
        FlatLightLaf.setup();
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("PasswordField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollPane.border", null);
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.selectionBackground", PRIMARY_SOFT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.selectionInactiveBackground", PRIMARY_SOFT);
        UIManager.put("Table.selectionInactiveForeground", TEXT);
        UIManager.put("TableHeader.height", 36);
        UIManager.put("TableHeader.background", new Color(0xF8F8FB));
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.separatorColor", new Color(0xF8F8FB));
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
        UIManager.put("ProgressBar.arc", 999);
        UIManager.put("OptionPane.background", SURFACE);
    }

    public static Font font(int style, float size) {
        return UIManager.getFont("defaultFont").deriveFont(style, size);
    }
}
