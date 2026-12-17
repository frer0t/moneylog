package dev.frerot.moneylog.view.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Theme;

public class GaugeChart extends JComponent {

    private static final double START = 210;
    private static final double SWEEP = 240;
    private static final double GAP = 7;
    private static final Color TRACK = new Color(0xF1F1F5);

    private final double[] shares;
    private final Color[] colors;
    private final String value;
    private final String caption;

    public GaugeChart(double[] shares, Color[] colors, String value, String caption) {
        this.shares = shares;
        this.colors = colors;
        this.value = value;
        this.caption = caption;
        setPreferredSize(new Dimension(1, 132));
        setMinimumSize(new Dimension(1, 110));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        float stroke = 11f;
        int size = (int) Math.min(getWidth() - stroke * 2, (getHeight() - stroke) / 0.82);
        int x = (getWidth() - size) / 2;
        int y = (int) (stroke / 2) + 2;
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        double total = 0;
        for (double share : shares) {
            total += share;
        }
        if (total <= 0) {
            g2.setColor(TRACK);
            g2.draw(new Arc2D.Double(x, y, size, size, START, -SWEEP, Arc2D.OPEN));
        } else {
            int parts = 0;
            for (double share : shares) {
                parts += share > 0 ? 1 : 0;
            }
            double usable = SWEEP - GAP * Math.max(0, parts - 1);
            double angle = START;
            for (int i = 0; i < shares.length; i++) {
                if (shares[i] <= 0) {
                    continue;
                }
                double extent = Math.max(1, usable * shares[i] / total);
                g2.setColor(colors[i % colors.length]);
                g2.draw(new Arc2D.Double(x, y, size, size, angle, -extent, Arc2D.OPEN));
                angle -= extent + GAP;
            }
        }

        int centerY = y + size / 2;
        g2.setFont(Theme.font(Font.BOLD, 20f));
        FontMetrics big = g2.getFontMetrics();
        g2.setColor(Theme.TEXT);
        g2.drawString(value, getWidth() / 2 - big.stringWidth(value) / 2, centerY + big.getAscent() / 2 - 2);
        g2.setFont(Theme.font(Font.PLAIN, 11.5f));
        FontMetrics small = g2.getFontMetrics();
        g2.setColor(Theme.MUTED);
        g2.drawString(caption, getWidth() / 2 - small.stringWidth(caption) / 2,
                centerY + big.getAscent() / 2 + small.getHeight());
        g2.dispose();
    }
}
