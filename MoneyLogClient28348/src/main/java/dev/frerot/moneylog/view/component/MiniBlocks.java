package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

public class MiniBlocks extends JComponent {

    private static final int ROWS = 4;
    private static final int SIZE = 11;
    private static final int GAP = 3;
    private static final Color EMPTY = new Color(0xF0F0F4);
    private static final Color[] SHADES = { new Color(0xCDEAE1), new Color(0x9BD4C3), new Color(0x5FB8A0),
            new Color(0x2E9178) };

    private final double[] values;

    public MiniBlocks(double[] values) {
        this.values = values;
        Dimension size = new Dimension(values.length * (SIZE + GAP), ROWS * (SIZE + GAP));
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
        for (int column = 0; column < values.length; column++) {
            int filled = max <= 0 ? 0 : (int) Math.ceil(ROWS * values[column] / max);
            for (int row = 0; row < ROWS; row++) {
                int fromBottom = ROWS - 1 - row;
                g2.setColor(fromBottom < filled ? SHADES[Math.min(SHADES.length - 1, fromBottom)] : EMPTY);
                g2.fillRoundRect(column * (SIZE + GAP), row * (SIZE + GAP), SIZE, SIZE, 4, 4);
            }
        }
        g2.dispose();
    }
}
