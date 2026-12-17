package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Badge;
import dev.frerot.moneylog.view.component.Logo;
import dev.frerot.moneylog.view.component.Ui;

public abstract class AuthFrame extends JFrame {

    private final JPanel formHolder = new JPanel(new GridBagLayout());

    protected AuthFrame(String title) {
        super("Money Log - " + title);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.SURFACE);
        root.add(new BrandPanel(), BorderLayout.WEST);
        formHolder.setBackground(Theme.SURFACE);
        root.add(formHolder, BorderLayout.CENTER);
        setContentPane(root);
        setMinimumSize(new Dimension(960, 640));
    }

    protected void setForm(JComponent form, int width) {
        form.setPreferredSize(new Dimension(width, form.getPreferredSize().height));
        formHolder.removeAll();
        formHolder.add(form);
        pack();
        setLocationRelativeTo(null);
    }

    private static final class BrandPanel extends JPanel {

        BrandPanel() {
            super(new BorderLayout());
            setPreferredSize(new Dimension(400, 640));
            setBorder(BorderFactory.createEmptyBorder(36, 40, 32, 40));
            setOpaque(false);

            add(new Logo(Color.WHITE, 20f), BorderLayout.NORTH);

            JLabel headline = Ui.label("<html>Take control<br>of your money.</html>", Font.BOLD, 32f, Color.WHITE);
            JLabel tagline = Ui.label(
                    "<html>Track accounts, spending and budgets in one calm place.</html>",
                    Font.PLAIN, 14.5f, new Color(255, 255, 255, 210));
            add(Ui.column(0,
                    headline,
                    spaced(tagline, 14),
                    spaced(feature("Every account in one view"), 34),
                    spaced(feature("Budgets that warn you early"), 14),
                    spaced(feature("Reports you can print or export"), 14)), BorderLayout.CENTER);

            add(Ui.label("Secured with password + email code", Font.PLAIN, 12f, new Color(255, 255, 255, 170)),
                    BorderLayout.SOUTH);
        }

        private static JComponent spaced(JComponent component, int top) {
            component.setBorder(BorderFactory.createEmptyBorder(top, 0, 0, 0));
            return component;
        }

        private static JPanel feature(String text) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.add(new Badge("✓", Color.WHITE, new Color(255, 255, 255, 50), 26), BorderLayout.WEST);
            row.add(Ui.label(text, Font.PLAIN, 14f, Color.WHITE), BorderLayout.CENTER);
            return row;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x8F72FF), w, h, Theme.PRIMARY_DARK));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 255, 255, 22));
            g2.fillOval(w - 220, -120, 340, 340);
            g2.fillOval(-140, h - 220, 320, 320);
            g2.setColor(new Color(255, 255, 255, 14));
            g2.fillOval(w - 140, h - 300, 220, 220);
            g2.dispose();
        }
    }
}
