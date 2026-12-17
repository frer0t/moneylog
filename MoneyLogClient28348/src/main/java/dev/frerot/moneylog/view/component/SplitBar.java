package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Theme;

public class SplitBar extends JComponent {

    public record Segment(String label, double share, Color color) {
    }

    private final List<Segment> segments;

    public SplitBar(List<Segment> segments) {
        this.segments = segments;
        setFont(Theme.font(Font.PLAIN, 11.5f));
        setPreferredSize(new Dimension(0, 50));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int gap = 4;
        int width = getWidth() - gap * (segments.size() - 1);
        int x = 0;
        int barY = fm.getHeight() + 4;
        for (int i = 0; i < segments.size(); i++) {
            Segment segment = segments.get(i);
            int w = i == segments.size() - 1 ? getWidth() - x : (int) Math.round(width * segment.share());
            w = Math.max(w, 6);
            String percent = Math.round(segment.share() * 100) + "%";
            g2.setColor(Theme.MUTED);
            g2.drawString(percent, x + w / 2 - fm.stringWidth(percent) / 2, fm.getAscent());
            g2.setColor(segment.color());
            g2.fillRoundRect(x, barY, w, 8, 8, 8);
            int labelY = barY + 8 + 6 + fm.getAscent();
            int labelWidth = fm.stringWidth(segment.label()) + 12;
            int lx = x + w / 2 - labelWidth / 2;
            g2.fillOval(lx, labelY - fm.getAscent() / 2 - 3, 6, 6);
            g2.setColor(Theme.MUTED);
            g2.drawString(segment.label(), lx + 12, labelY);
            x += w + gap;
        }
        g2.dispose();
    }
}
