package dev.frerot.moneylog.view.component;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.util.Theme;

public class CalendarPanel extends JPanel {

    public enum Mode {
        SINGLE, RANGE
    }

    private static final int CELL = 36;
    private static final int HEAD = 28;
    private static final Color FAINT = new Color(0xC4C4D0);
    private static final Color HOVER = new Color(0xF1F1F5);
    private static final String[] WEEK = { "Mo", "Tu", "We", "Th", "Fr", "Sa", "Su" };
    private static final DateTimeFormatter TITLE = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final Mode mode;
    private final JLabel title = Ui.label("", Font.BOLD, 14f, Theme.TEXT);
    private final Grid grid = new Grid();
    private YearMonth shown = YearMonth.now();
    private LocalDate start;
    private LocalDate end;
    private LocalDate min;
    private LocalDate max;
    private Runnable onChange = () -> {
    };

    public CalendarPanel(Mode mode) {
        super(new BorderLayout(0, 8));
        this.mode = mode;
        setOpaque(false);
        JPanel head = Ui.transparent(new BorderLayout());
        title.setHorizontalAlignment(SwingConstants.CENTER);
        head.add(nav(RemixiconAL.ARROW_LEFT_S_LINE, "Previous month", -1), BorderLayout.WEST);
        head.add(title, BorderLayout.CENTER);
        head.add(nav(RemixiconAL.ARROW_RIGHT_S_LINE, "Next month", 1), BorderLayout.EAST);
        add(head, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
        refresh();
    }

    private JButton nav(Ikon icon, String tip, int step) {
        JButton button = new JButton(Ui.icon(icon, 16, Theme.TEXT));
        button.setToolTipText(tip);
        button.putClientProperty(FlatClientProperties.STYLE, "arc:10; borderWidth:0; focusWidth:0;"
                + "innerFocusWidth:0; margin:0,0,0,0; background:#FFFFFF; hoverBackground:#F1F1F5;"
                + "pressedBackground:#E8E8EF");
        button.setPreferredSize(new Dimension(30, 30));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> {
            shown = shown.plusMonths(step);
            refresh();
        });
        return button;
    }

    public void onChange(Runnable action) {
        onChange = action;
    }

    public void setMax(LocalDate max) {
        this.max = max;
        grid.repaint();
    }

    public void setMin(LocalDate min) {
        this.min = min;
        grid.repaint();
    }

    public void setDate(LocalDate date) {
        setRange(date, date);
    }

    public void setRange(LocalDate from, LocalDate to) {
        start = from;
        end = mode == Mode.SINGLE ? from : to;
        LocalDate focus = to != null ? to : from;
        shown = YearMonth.from(focus == null ? LocalDate.now() : focus);
        refresh();
    }

    public LocalDate date() {
        return start;
    }

    public LocalDate start() {
        return start;
    }

    public LocalDate end() {
        return end;
    }

    private void refresh() {
        title.setText(shown.format(TITLE));
        grid.repaint();
    }

    private void pick(LocalDate day) {
        if (mode == Mode.SINGLE || start == null || end != null || day.isBefore(start)) {
            start = day;
            end = mode == Mode.SINGLE ? day : null;
        } else {
            end = day;
        }
        if (!YearMonth.from(day).equals(shown)) {
            shown = YearMonth.from(day);
        }
        refresh();
        onChange.run();
    }

    private boolean disabled(LocalDate day) {
        return (max != null && day.isAfter(max)) || (min != null && day.isBefore(min));
    }

    private class Grid extends JComponent {

        private LocalDate hover;

        Grid() {
            Dimension size = new Dimension(CELL * 7, HEAD + CELL * 6);
            setPreferredSize(size);
            setMinimumSize(size);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    LocalDate day = at(e.getX(), e.getY());
                    if (day == null ? hover != null : !day.equals(hover)) {
                        hover = day;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = null;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    LocalDate day = at(e.getX(), e.getY());
                    if (day != null && !disabled(day)) {
                        pick(day);
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private int left() {
            return (getWidth() - CELL * 7) / 2;
        }

        private LocalDate first() {
            LocalDate first = shown.atDay(1);
            return first.minusDays(first.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
        }

        private LocalDate at(int x, int y) {
            int column = (x - left()) / CELL;
            int row = (y - HEAD) / CELL;
            if (x < left() || y < HEAD || column > 6 || row > 5) {
                return null;
            }
            return first().plusDays(row * 7L + column);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int left = left();
            g2.setFont(Theme.font(Font.PLAIN, 11.5f));
            FontMetrics small = g2.getFontMetrics();
            g2.setColor(Theme.MUTED);
            for (int i = 0; i < 7; i++) {
                g2.drawString(WEEK[i], left + i * CELL + (CELL - small.stringWidth(WEEK[i])) / 2,
                        HEAD / 2 + small.getAscent() / 2 - 2);
            }

            Font plain = Theme.font(Font.PLAIN, 13f);
            Font bold = Theme.font(Font.BOLD, 13f);
            LocalDate today = LocalDate.now();
            LocalDate from = start;
            LocalDate to = end != null ? end : (mode == Mode.RANGE && start != null && hover != null
                    && !hover.isBefore(start) && !disabled(hover) ? hover : start);
            LocalDate day = first();
            for (int row = 0; row < 6; row++) {
                for (int column = 0; column < 7; column++, day = day.plusDays(1)) {
                    int x = left + column * CELL;
                    int y = HEAD + row * CELL;
                    boolean inMonth = YearMonth.from(day).equals(shown);
                    boolean edge = day.equals(from) || day.equals(to);
                    boolean inside = from != null && to != null && day.isAfter(from) && day.isBefore(to);
                    if (inside || (edge && from != null && to != null && !from.equals(to))) {
                        g2.setColor(Theme.PRIMARY_SOFT);
                        int bandLeft = day.equals(from) ? x + CELL / 2 : x;
                        int bandRight = day.equals(to) ? x + CELL / 2 : x + CELL;
                        g2.fillRect(bandLeft, y + 2, bandRight - bandLeft, CELL - 4);
                    }
                    if (edge) {
                        g2.setColor(Theme.PRIMARY);
                        g2.fillRoundRect(x + 2, y + 2, CELL - 4, CELL - 4, 12, 12);
                    } else if (day.equals(hover) && !disabled(day)) {
                        g2.setColor(inside ? new Color(0xD3ECE4) : HOVER);
                        g2.fillRoundRect(x + 2, y + 2, CELL - 4, CELL - 4, 12, 12);
                    }
                    if (day.equals(today) && !edge) {
                        g2.setColor(Theme.PRIMARY);
                        g2.setStroke(new BasicStroke(1.4f));
                        g2.drawRoundRect(x + 3, y + 3, CELL - 7, CELL - 7, 11, 11);
                    }
                    g2.setFont(edge || day.equals(today) ? bold : plain);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.setColor(edge ? Color.WHITE : disabled(day) || !inMonth ? FAINT : Theme.TEXT);
                    String text = String.valueOf(day.getDayOfMonth());
                    g2.drawString(text, x + (CELL - fm.stringWidth(text)) / 2,
                            y + (CELL - fm.getHeight()) / 2 + fm.getAscent());
                }
            }
            g2.dispose();
        }
    }
}
