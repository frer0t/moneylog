package dev.frerot.moneylog.view.component;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JPanel;

import dev.frerot.moneylog.util.Theme;

public class AccentCard extends JPanel {


    public AccentCard(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(Theme.PRIMARY);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 18, 18);
        g2.setClip(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 18, 18));
        sheet(g2, w - 150, 8, -0.12, 60);
        sheet(g2, w - 118, 14, 0.02, 80);
        sheet(g2, w - 92, 22, 0.14, 105);
        g2.dispose();
    }

    private static void sheet(Graphics2D g2, int x, int y, double angle, int alpha) {
        AffineTransform saved = g2.getTransform();
        g2.rotate(angle, x + 45, y + 40);
        g2.setColor(new Color(255, 255, 255, alpha));
        g2.fillRoundRect(x, y, 90, 70, 12, 12);
        g2.setColor(new Color(255, 255, 255, Math.min(255, alpha + 70)));
        g2.fillRoundRect(x + 10, y + 12, 34, 5, 5, 5);
        g2.fillRoundRect(x + 10, y + 24, 56, 4, 4, 4);
        g2.fillRoundRect(x + 10, y + 34, 44, 4, 4, 4);
        g2.setTransform(saved);
    }
}
