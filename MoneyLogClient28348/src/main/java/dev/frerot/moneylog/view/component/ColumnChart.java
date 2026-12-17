package dev.frerot.moneylog.view.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;

public class ColumnChart extends JComponent {

    private static final Color BAR_TOP = new Color(0xE9E9EF);
    private static final Color BAR_BOTTOM = new Color(0xF8F8FA);
    private static final Color BAR_CAP = new Color(0xD6D6DF);
    private static final Color HIGHLIGHT_TOP = new Color(0xB9E0D4);
    private static final Color HIGHLIGHT_BOTTOM = new Color(0xF1F9F6);

    private List<String> labels = List.of();
    private double[] values = new double[0];
    private int highlight = -1;

    public ColumnChart() {
        setFont(Theme.font(Font.PLAIN, 11.5f));
    }

    public void setData(List<String> labels, double[] values, int highlight) {
        this.labels = labels;
        this.values = values;
        this.highlight = highlight;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();

        double max = 0;
        for (double value : values) {
            max = Math.max(max, value);
        }
        double step = niceStep(max / 5);
        double top = step * 5;

        int labelWidth = 0;
        for (int i = 0; i <= 5; i++) {
            labelWidth = Math.max(labelWidth, fm.stringWidth(Formats.compact(step * i)));
        }
        int left = labelWidth + 14;
        int bottom = fm.getHeight() + 10;
        int chartTop = 30;
        int chartHeight = getHeight() - bottom - chartTop;
        int chartWidth = getWidth() - left;

        for (int i = 0; i <= 5; i++) {
            int y = chartTop + chartHeight - (int) (chartHeight * i / 5.0);
            g2.setColor(Theme.MUTED);
            String text = Formats.compact(step * i);
            g2.drawString(text, left - 10 - fm.stringWidth(text), y + fm.getAscent() / 2 - 1);
        }
        if (labels.isEmpty() || chartHeight <= 0) {
            g2.dispose();
            return;
        }

        int slot = chartWidth / labels.size();
        int bar = Math.max(8, (int) (slot * 0.72));
        int baseline = chartTop + chartHeight;
        for (int i = 0; i < labels.size(); i++) {
            int x = left + slot * i + (slot - bar) / 2;
            int height = top == 0 ? 0 : (int) Math.round(chartHeight * values[i] / top);
            height = Math.max(height, 6);
            int y = baseline - height;
            boolean hot = i == highlight && values[i] > 0;
            g2.setPaint(new GradientPaint(0, y, hot ? HIGHLIGHT_TOP : BAR_TOP, 0, baseline,
                    hot ? HIGHLIGHT_BOTTOM : BAR_BOTTOM));
            g2.fill(new RoundRectangle2D.Float(x, y, bar, height + 6, 6, 6));
            g2.setColor(hot ? Theme.PRIMARY : BAR_CAP);
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(x + 1, y + 1, x + bar - 2, y + 1);
            g2.setColor(i == highlight ? Theme.TEXT : Theme.MUTED);
            String label = labels.get(i);
            g2.drawString(label, x + bar / 2 - fm.stringWidth(label) / 2, getHeight() - 4);
            if (hot) {
                bubble(g2, Formats.compact(values[i]), x + bar / 2, y - 8);
            }
        }
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(left, baseline, getWidth(), baseline);
        g2.dispose();
    }

    private void bubble(Graphics2D g2, String text, int centerX, int bottomY) {
        Font font = Theme.font(Font.BOLD, 11f);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int width = fm.stringWidth(text) + 16;
        int height = fm.getHeight() + 4;
        int x = centerX - width / 2;
        int y = bottomY - height;
        g2.setColor(Theme.PRIMARY);
        g2.fillRoundRect(x, y, width, height, height, height);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x + 8, y + (height - fm.getHeight()) / 2 + fm.getAscent());
        g2.setFont(getFont());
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
