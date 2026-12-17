package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Year;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.AuthIllustration;
import dev.frerot.moneylog.view.component.Logo;
import dev.frerot.moneylog.view.component.LogoMark;
import dev.frerot.moneylog.view.component.Ui;

public abstract class AuthFrame extends JFrame {

    private static final Color SIDE_BACKGROUND = new Color(0xF4F6F5);

    private final JPanel formHolder = new JPanel(new GridBagLayout());

    protected AuthFrame(String title) {
        super("Money Log - " + title);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        LogoMark.applyTo(this);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.SURFACE);
        root.add(buildSide(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.SURFACE);
        formHolder.setBackground(Theme.SURFACE);
        right.add(formHolder, BorderLayout.CENTER);
        JLabel footer = Ui.label("© " + Year.now() + " Money Log. All rights reserved.", Font.PLAIN, 11.5f,
                Theme.MUTED);
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 0, 26, 0));
        right.add(footer, BorderLayout.SOUTH);
        root.add(right, BorderLayout.CENTER);

        setContentPane(root);
        setMinimumSize(new Dimension(1040, 680));
    }

    protected void setForm(JComponent form, int width) {
        form.setPreferredSize(new Dimension(width, form.getPreferredSize().height));
        formHolder.removeAll();
        formHolder.add(form);
        pack();
        setLocationRelativeTo(null);
    }

    private static JComponent buildSide() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(SIDE_BACKGROUND);
        side.setPreferredSize(new Dimension(480, 680));
        side.setBorder(BorderFactory.createEmptyBorder(40, 56, 40, 56));
        side.add(Ui.flow(FlowLayout.LEFT, 0, new Logo(Theme.TEXT, 17f)), BorderLayout.NORTH);

        JPanel center = Ui.transparent(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0;
        center.add(new AuthIllustration(), c);
        c.gridy = 1;
        c.insets = new Insets(44, 0, 0, 0);
        center.add(Ui.label("Your money, clearly.", Font.BOLD, 26f, Theme.TEXT), c);
        c.gridy = 2;
        c.insets = new Insets(12, 0, 0, 0);
        center.add(Ui.label("<html>Track your expenses, income, budgets<br>and accounts in one place.</html>", Font.PLAIN,
                14.5f, Theme.MUTED), c);
        side.add(center, BorderLayout.CENTER);
        return side;
    }
}
