package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;
import javax.swing.JComponent;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.swing.FontIcon;

import dev.frerot.moneylog.util.Theme;

public class Badge extends JComponent {

    private final String text;
    private final Color foreground;
    private final Color background;
    private Icon icon;

    public Badge(String text, Color foreground, Color background, int size) {
        this.text = text;
        this.foreground = foreground;
        this.background = background;
        setFont(Theme.font(Font.BOLD, size * 0.4f));
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    public static Badge icon(Ikon ikon, Color foreground, Color background, int size) {
        Badge badge = new Badge("", foreground, background, size);
        badge.icon = FontIcon.of(ikon, Math.round(size * 0.5f), foreground);
        return badge;
    }

    public static Badge initials(String name, int size) {
        return initials(name, Theme.PRIMARY, Theme.PRIMARY_SOFT, size);
    }

    public static Badge initials(String name, Color foreground, Color background, int size) {
        StringBuilder initials = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return new Badge(initials.toString(), foreground, background, size);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int d = Math.min(getWidth(), getHeight());
        g2.setColor(background);
        g2.fillOval(0, 0, d, d);
        if (icon != null) {
            icon.paintIcon(this, g2, (d - icon.getIconWidth()) / 2, (d - icon.getIconHeight()) / 2);
            g2.dispose();
            return;
        }
        g2.setColor(foreground);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int x = (d - fm.stringWidth(text)) / 2;
        int y = (d - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, x, y);
        g2.dispose();
    }
}
