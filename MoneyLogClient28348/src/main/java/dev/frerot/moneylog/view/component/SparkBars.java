package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

public class SparkBars extends JComponent {

    private static final int BAR = 3;
    private static final int GAP = 3;

    private final double[] values;
    private final Color color;
    private final Color empty;

    public SparkBars(double[] values, Color color, Color empty, int height) {
        this.values = values;
        this.color = color;
        this.empty = empty;
        Dimension size = new Dimension(values.length * (BAR + GAP) - GAP, height);
        setPreferredSize(size);
        setMinimumSize(size);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double max = 0;
        for (double value : values) {
            max = Math.max(max, value);
        }
        int height = getHeight();
        for (int i = 0; i < values.length; i++) {
            int bar = max <= 0 ? 0 : (int) Math.round(height * values[i] / max);
            int x = i * (BAR + GAP);
            if (bar < 4) {
                g2.setColor(empty);
                g2.fillRoundRect(x, height - 4, BAR, 4, BAR, BAR);
            } else {
                g2.setColor(color);
                g2.fillRoundRect(x, height - bar, BAR, bar, BAR, BAR);
            }
        }
        g2.dispose();
    }
}
