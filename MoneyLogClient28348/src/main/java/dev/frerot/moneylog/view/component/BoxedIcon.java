package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

public class BoxedIcon implements Icon {

    private static final Color BOX = Color.WHITE;
    private static final Color BOX_BORDER = new Color(0xE6EAE8);

    private final Icon inner;
    private final int size;
    private final Color fill;
    private final Color border;

    public BoxedIcon(Icon inner, int size) {
        this(inner, size, BOX, BOX_BORDER);
    }

    public BoxedIcon(Icon inner, int size, Color fill) {
        this(inner, size, fill, null);
    }

    private BoxedIcon(Icon inner, int size, Color fill, Color border) {
        this.inner = inner;
        this.size = size;
        this.fill = fill;
        this.border = border;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int arc = Math.max(9, size / 3);
        g2.setColor(fill);
        g2.fillRoundRect(x, y, size - 1, size - 1, arc, arc);
        if (border != null) {
            g2.setColor(border);
            g2.drawRoundRect(x, y, size - 1, size - 1, arc, arc);
        }
        inner.paintIcon(c, g2, x + (size - inner.getIconWidth()) / 2, y + (size - inner.getIconHeight()) / 2);
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
