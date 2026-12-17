package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

import dev.frerot.moneylog.util.Theme;

public class Logo extends JComponent {

    private static final String NAME = "Money Log";

    private final Color textColor;
    private final int markSize;
    private final int gap;

    public Logo(Color textColor, float textSize) {
        this.textColor = textColor;
        this.markSize = Math.round(textSize * 1.75f);
        this.gap = Math.round(textSize * 0.55f);
        setFont(Theme.font(Font.BOLD, textSize));
        FontMetrics fm = getFontMetrics(getFont());
        setPreferredSize(new Dimension(markSize + gap + fm.stringWidth(NAME) + 2,
                Math.max(markSize, fm.getHeight()) + 2));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int top = (getHeight() - markSize) / 2;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(LogoMark.image(), 0, top, markSize, markSize, null);
        g2.setFont(getFont());
        g2.setColor(textColor);
        FontMetrics fm = g2.getFontMetrics();
        int baseline = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(NAME, markSize + gap, baseline);
        g2.dispose();
    }
}
