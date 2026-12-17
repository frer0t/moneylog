package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;

public class FillCard extends JPanel {

    private final Color background;
    private final Color fill;
    private final double share;
    private final int radius;

    public FillCard(LayoutManager layout, Color background, Color fill, double share, int radius) {
        super(layout);
        this.background = background;
        this.fill = fill;
        this.share = Math.max(0, Math.min(1, share));
        this.radius = radius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius);
        g2.setColor(background);
        g2.fill(shape);
        g2.clip(shape);
        g2.setColor(fill);
        g2.fillRect(0, 0, (int) Math.round(getWidth() * share), getHeight());
        g2.dispose();
    }
}
