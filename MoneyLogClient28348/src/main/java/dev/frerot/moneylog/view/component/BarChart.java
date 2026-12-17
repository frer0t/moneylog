package dev.frerot.moneylog.view.component;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;

public class BarChart extends JComponent {

    private List<String> labels = List.of();
    private double[] income = new double[0];
    private double[] expenses = new double[0];

    public BarChart() {
        setFont(Theme.font(Font.PLAIN, 11.5f));
    }

    public void setData(List<String> labels, double[] income, double[] expenses) {
        this.labels = labels;
        this.income = income;
        this.expenses = expenses;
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
        for (int i = 0; i < labels.size(); i++) {
            max = Math.max(max, Math.max(income[i], expenses[i]));
        }
        double step = niceStep(max / 4);
        double top = step * 4;

        int labelWidth = 0;
        for (int i = 0; i <= 4; i++) {
            labelWidth = Math.max(labelWidth, fm.stringWidth(Formats.compact(step * i)));
        }
        int left = labelWidth + 14;
        int bottom = fm.getHeight() + 10;
        int chartTop = fm.getHeight() / 2;
        int chartHeight = getHeight() - bottom - chartTop;
        int chartWidth = getWidth() - left;

        for (int i = 0; i <= 4; i++) {
            int y = chartTop + chartHeight - (int) (chartHeight * i / 4.0);
            g2.setColor(Theme.BORDER);
            g2.drawLine(left, y, getWidth(), y);
            g2.setColor(Theme.MUTED);
            String text = Formats.compact(step * i);
            g2.drawString(text, left - 10 - fm.stringWidth(text), y + fm.getAscent() / 2 - 1);
        }

        if (labels.isEmpty()) {
            g2.dispose();
            return;
        }
        int slot = chartWidth / labels.size();
        int bar = Math.max(6, Math.min(16, slot / 5));
        for (int i = 0; i < labels.size(); i++) {
            int center = left + slot * i + slot / 2;
            drawBar(g2, center - bar - 2, bar, income[i], top, chartTop, chartHeight, true);
            drawBar(g2, center + 2, bar, expenses[i], top, chartTop, chartHeight, false);
            g2.setColor(Theme.MUTED);
            String label = labels.get(i);
            g2.drawString(label, center - fm.stringWidth(label) / 2, getHeight() - 4);
        }
        g2.dispose();
    }

    private void drawBar(Graphics2D g2, int x, int width, double value, double top, int chartTop, int chartHeight,
            boolean income) {
        int height = top == 0 ? 0 : (int) Math.round(chartHeight * value / top);
        if (height <= 0) {
            return;
        }
        height = Math.max(height, width / 2);
        int y = chartTop + chartHeight - height;
        g2.setColor(income ? Theme.INCOME : Theme.EXPENSE);
        g2.fillRoundRect(x, y, width, height, width / 2 + 2, width / 2 + 2);
        g2.fillRect(x, y + Math.min(height, width / 2), width, height - Math.min(height, width / 2));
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
