package dev.frerot.moneylog.view.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Theme;

public class Logo extends JComponent {

    private final Color color;
    private final float textSize;

    public Logo(Color color, float textSize) {
        this.color = color;
        this.textSize = textSize;
        setFont(Theme.font(Font.BOLD, textSize));
        int width = getFontMetrics(getFont()).stringWidth("Money Log") + (int) (textSize * 1.9f);
        setPreferredSize(new Dimension(width, (int) (textSize * 1.6f)));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int d = (int) (textSize * 1.15f);
        int top = (getHeight() - d) / 2;
        g2.setColor(color);
        g2.setStroke(new BasicStroke(textSize / 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(2, top, d, d, 60, 300);
        g2.fillOval(2 + d / 2 - d / 8, top + d / 2 - d / 8, d / 4, d / 4);
        g2.setFont(getFont());
        int baseline = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
        g2.drawString("Money Log", d + (int) (textSize * 0.6f), baseline);
        g2.dispose();
    }
}
