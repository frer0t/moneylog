package dev.frerot.moneylog.view.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;

public class StackedBars extends JComponent {

    private static final int TICKS = 4;
    private static final int GAP = 3;
    private static final Color GRID = new Color(0xF1F1F5);

    private final List<String> labels;
    private final double[][] values;
    private final Color[] colors;

    public StackedBars(List<String> labels, double[][] values, Color[] colors) {
        this.labels = labels;
        this.values = values;
        this.colors = colors;
        setFont(Theme.font(Font.PLAIN, 11f));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();

        double max = 0;
        for (double[] month : values) {
            double sum = 0;
            for (double value : month) {
                sum += value;
            }
            max = Math.max(max, sum);
        }
        double step = niceStep(max / TICKS);
        double top = step * TICKS;

        int labelWidth = 0;
        for (int i = 0; i <= TICKS; i++) {
            labelWidth = Math.max(labelWidth, fm.stringWidth(Formats.compact(step * i)));
        }
        int left = labelWidth + 12;
        int chartTop = fm.getAscent() / 2 + 2;
        int baseline = getHeight() - fm.getHeight() - 8;
        int chartHeight = baseline - chartTop;
        if (chartHeight <= 0 || labels.isEmpty()) {
            g2.dispose();
            return;
        }

        g2.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= TICKS; i++) {
            int y = baseline - (int) Math.round(chartHeight * i / (double) TICKS);
            g2.setColor(GRID);
            g2.drawLine(left, y, getWidth(), y);
            g2.setColor(Theme.MUTED);
            String text = Formats.compact(step * i);
            g2.drawString(text, left - 10 - fm.stringWidth(text), y + fm.getAscent() / 2 - 1);
        }

        int slot = (getWidth() - left) / labels.size();
        int bar = Math.max(10, Math.min(46, (int) (slot * 0.62)));
        for (int i = 0; i < labels.size(); i++) {
            int x = left + slot * i + (slot - bar) / 2;
            int y = baseline;
            for (int s = 0; s < values[i].length; s++) {
                int height = top == 0 ? 0 : (int) Math.round(chartHeight * values[i][s] / top);
                if (height <= 0) {
                    continue;
                }
                int drawn = Math.max(2, height - GAP);
                g2.setColor(colors[s % colors.length]);
                g2.fillRoundRect(x, y - drawn, bar, drawn, 7, 7);
                y -= height;
            }
            boolean last = i == labels.size() - 1;
            g2.setColor(last ? Theme.TEXT : Theme.MUTED);
            String label = labels.get(i);
            g2.drawString(label, x + bar / 2 - fm.stringWidth(label) / 2, getHeight() - 4);
        }
        g2.dispose();
    }

    private static double niceStep(double raw) {
        if (raw <= 0) {
            return 1000;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double fraction = raw / magnitude;
        double nice = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 2.5 ? 2.5 : fraction <= 5 ? 5 : 10;
        return nice * magnitude;
    }
}
