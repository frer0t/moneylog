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
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;

import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;
import org.kordamp.ikonli.swing.FontIcon;

import dev.frerot.moneylog.util.Theme;

public class AuthIllustration extends JComponent {

    private static final Color[] SEGMENT_COLORS = { Theme.PRIMARY, Theme.EXPENSE, Theme.DANGER, Theme.WARNING };
    private static final double[] SEGMENTS = { 0.34, 0.24, 0.18, 0.14 };

    public AuthIllustration() {
        setPreferredSize(new Dimension(330, 296));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        balanceCard(g2, 40, 8, 178, 122);
        transactionCard(g2, 4, 162, 186, 128);
        donutCard(g2, 164, 116, 156, 156);
        g2.dispose();
    }

    private static void card(Graphics2D g2, int x, int y, int w, int h) {
        for (int i = 6; i >= 1; i--) {
            g2.setColor(new Color(20, 40, 30, 5));
            g2.fill(new RoundRectangle2D.Float(x - i, y - i + 4, w + 2 * i, h + 2 * i, 22 + i, 22 + i));
        }
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Float(x, y, w, h, 20, 20));
    }

    private static void balanceCard(Graphics2D g2, int x, int y, int w, int h) {
        card(g2, x, y, w, h);
        g2.setColor(Theme.PRIMARY_SOFT);
        g2.fill(new RoundRectangle2D.Float(x + 16, y + 16, 34, 34, 12, 12));
        FontIcon wallet = FontIcon.of(RemixiconMZ.WALLET_3_LINE, 19, Theme.PRIMARY);
        wallet.paintIcon(null, g2, x + 16 + (34 - wallet.getIconWidth()) / 2, y + 16 + (34 - wallet.getIconHeight()) / 2);
        text(g2, "CURRENT BALANCE", x + 16, y + 74, Font.BOLD, 10f, Theme.MUTED);
        text(g2, "RWF", x + 16, y + 102, Font.BOLD, 12f, Theme.MUTED);
        text(g2, "1,250,000", x + 48, y + 103, Font.BOLD, 22f, Theme.PRIMARY);
    }

    private static void transactionCard(Graphics2D g2, int x, int y, int w, int h) {
        card(g2, x, y, w, h);
        g2.setColor(new Color(0xCFD8D4));
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] { 5f, 5f },
                0f));
        g2.draw(new RoundRectangle2D.Float(x + 10, y + 10, w - 20, h - 20, 14, 14));
        int cx = x + w / 2;
        g2.setColor(Theme.PRIMARY);
        g2.fillOval(cx - 17, y + 22, 34, 34);
        FontIcon plus = FontIcon.of(RemixiconAL.ADD_LINE, 20, Color.WHITE);
        plus.paintIcon(null, g2, cx - plus.getIconWidth() / 2, y + 22 + (34 - plus.getIconHeight()) / 2);
        centered(g2, "New transaction", cx, y + 80, Font.BOLD, 13f, Theme.TEXT);
        centered(g2, "income or expense", cx, y + 99, Font.PLAIN, 11.5f, Theme.MUTED);
    }

    private static void donutCard(Graphics2D g2, int x, int y, int w, int h) {
        card(g2, x, y, w, h);
        int size = 104;
        int dx = x + (w - size) / 2;
        int dy = y + (h - size) / 2;
        g2.setStroke(new BasicStroke(15f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(0xEEF1F0));
        g2.draw(new Arc2D.Double(dx, dy, size, size, 0, 360, Arc2D.OPEN));
        double start = 90;
        for (int i = 0; i < SEGMENTS.length; i++) {
            double extent = -360 * SEGMENTS[i];
            g2.setColor(SEGMENT_COLORS[i]);
            g2.draw(new Arc2D.Double(dx, dy, size, size, start - 2, extent + 4, Arc2D.OPEN));
            start += extent;
        }
        int cx = x + w / 2;
        centered(g2, "34%", cx, y + h / 2 + 4, Font.BOLD, 19f, Theme.TEXT);
        centered(g2, "Food", cx, y + h / 2 + 21, Font.PLAIN, 11f, Theme.MUTED);
    }

    private static void text(Graphics2D g2, String text, int x, int y, int style, float size, Color color) {
        g2.setFont(Theme.font(style, size));
        g2.setColor(color);
        g2.drawString(text, x, y);
    }

    private static void centered(Graphics2D g2, String text, int cx, int y, int style, float size, Color color) {
        g2.setFont(Theme.font(style, size));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(text, cx - fm.stringWidth(text) / 2, y);
    }
}
