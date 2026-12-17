package dev.frerot.moneylog.view.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;

import org.kordamp.ikonli.remixicon.RemixiconAL;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.util.Theme;

public class DatePicker extends JButton {

    public enum Look {
        FIELD, SHELL
    }

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final String FIELD = "arc:12; borderWidth:0; focusWidth:0; innerFocusWidth:0;"
            + "margin:6,10,6,12; background:#F4F6F5; hoverBackground:#EEF1F0; pressedBackground:#E8ECEA";
    private static final String SHELL = "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0;"
            + "margin:6,10,6,14; background:#FFFFFF; hoverBackground:#F6F6F8; pressedBackground:#F1F1F5";

    private final String placeholder;
    private final boolean optional;
    private LocalDate date;
    private LocalDate min;
    private LocalDate max;
    private Runnable onChange = () -> {
    };

    public DatePicker(String placeholder, boolean optional, Look look) {
        this.placeholder = placeholder;
        this.optional = optional;
        setIcon(new BoxedIcon(Ui.icon(RemixiconAL.CALENDAR_LINE, 15, Theme.MUTED), 28,
                look == Look.SHELL ? Theme.BACKGROUND : Color.WHITE));
        setIconTextGap(10);
        setHorizontalAlignment(SwingConstants.LEFT);
        setFont(Theme.font(Font.PLAIN, 13.5f));
        putClientProperty(FlatClientProperties.STYLE, look == Look.SHELL ? SHELL : FIELD);
        setPreferredSize(new Dimension(80, 46));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addActionListener(e -> open());
        update();
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
        update();
    }

    public void setMax(LocalDate max) {
        this.max = max;
    }

    public void setMin(LocalDate min) {
        this.min = min;
    }

    public void onChange(Runnable action) {
        onChange = action;
    }

    private void update() {
        setText(date == null ? placeholder : date.format(FORMAT));
        setForeground(date == null ? Theme.MUTED : Theme.TEXT);
    }

    private void choose(LocalDate value, JPopupMenu popup) {
        popup.setVisible(false);
        boolean changed = value == null ? date != null : !value.equals(date);
        setDate(value);
        if (changed) {
            onChange.run();
        }
    }

    private void open() {
        JPopupMenu popup = new JPopupMenu();
        CalendarPanel calendar = new CalendarPanel(CalendarPanel.Mode.SINGLE);
        calendar.setMax(max);
        calendar.setMin(min);
        calendar.setDate(date);
        calendar.onChange(() -> choose(calendar.date(), popup));

        JPanel footer = Ui.transparent(new BorderLayout());
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 0, 0, 0)));
        JButton today = Ui.linkButton("Today");
        today.addActionListener(e -> choose(LocalDate.now(), popup));
        footer.add(today, BorderLayout.WEST);
        if (optional) {
            JButton clear = Ui.linkButton("Clear");
            clear.putClientProperty(FlatClientProperties.STYLE, "foreground:#8B8B9E; hoverBackground:null;"
                    + "pressedBackground:null; margin:0,2,0,2; focusWidth:0");
            clear.addActionListener(e -> choose(null, popup));
            footer.add(clear, BorderLayout.EAST);
        }

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBackground(Theme.SURFACE);
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 8, 12));
        content.add(calendar, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        popup.add(content);
        popup.show(this, 0, getHeight() + 6);
    }
}
