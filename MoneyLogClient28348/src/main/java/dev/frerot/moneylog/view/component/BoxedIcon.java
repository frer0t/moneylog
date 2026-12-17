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

    public BoxedIcon(Icon inner, int size) {
        this.inner = inner;
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(BOX);
        g2.fillRoundRect(x, y, size - 1, size - 1, 9, 9);
        g2.setColor(BOX_BORDER);
        g2.drawRoundRect(x, y, size - 1, size - 1, 9, 9);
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
