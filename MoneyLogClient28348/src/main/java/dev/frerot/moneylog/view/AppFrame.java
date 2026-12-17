package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;

import com.formdev.flatlaf.FlatClientProperties;

import dev.frerot.moneylog.controller.AuthController;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Badge;
import dev.frerot.moneylog.view.component.Logo;
import dev.frerot.moneylog.view.component.LogoMark;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.Ui;

public abstract class AppFrame extends JFrame {

    private static final String NAV_STYLE = "arc:12; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:10,14,10,14;"
            + "background:#F4F4F8; foreground:#4A4A5C; hoverBackground:#EAEAF2; pressedBackground:#E4E4EE";
    private static final String NAV_SELECTED_STYLE = "arc:12; borderWidth:1; borderColor:#CBE7DF; focusWidth:0;"
            + "innerFocusWidth:0; margin:10,14,10,14; background:#FFFFFF; foreground:#2E9178;"
            + "hoverBackground:#FFFFFF";

    private static final Color NAV_ICON = new Color(0x7A7A8E);

    private final Page page;
    private final JPanel content = Ui.transparent(new BorderLayout());
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;

    protected AppFrame(Page page, String title, String subtitle) {
        super("Money Log - " + page.label());
        this.page = page;
        this.titleLabel = Ui.title(title);
        this.subtitleLabel = Ui.muted(subtitle);

        JPanel root = new JPanel(new BorderLayout(14, 0));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        root.add(buildSidebar(), BorderLayout.WEST);

        RoundedPanel main = new RoundedPanel(new BorderLayout(), Theme.SURFACE, Theme.BORDER, 24);
        main.add(buildHeader(), BorderLayout.NORTH);
        content.setBorder(BorderFactory.createEmptyBorder(20, 28, 24, 28));
        main.add(content, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);

        setContentPane(root);
        LogoMark.applyTo(this);
        setMinimumSize(new Dimension(1180, 760));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });
    }

    protected void setContent(JComponent component) {
        content.removeAll();
        content.add(component, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
    }

    protected void setTitles(String title, String subtitle) {
        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);
    }

    private JComponent buildSidebar() {
        JPanel sidebar = new JPanel(new GridBagLayout());
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(12, 6, 6, 0));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0;

        JPanel logo = Ui.transparent(new BorderLayout());
        logo.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        logo.add(new Logo(Theme.TEXT, 18f), BorderLayout.WEST);
        add(sidebar, logo, c, 0);
        add(sidebar, Ui.sectionLabel("Main menu"), c, 36);
        add(sidebar, navButton(Page.DASHBOARD), c, 10);
        add(sidebar, navButton(Page.ACCOUNTS), c, 4);
        add(sidebar, navButton(Page.TRANSACTIONS), c, 4);
        add(sidebar, navButton(Page.BUDGETS), c, 4);
        add(sidebar, navButton(Page.CATEGORIES), c, 4);
        add(sidebar, navButton(Page.REPORTS), c, 4);

        if (Session.isAdmin()) {
            add(sidebar, separator(), c, 18);
            add(sidebar, Ui.sectionLabel("Administration"), c, 18);
            add(sidebar, navButton(Page.USERS), c, 10);
        }

        c.weighty = 1;
        add(sidebar, Ui.transparent(new BorderLayout()), c, 0);
        c.weighty = 0;

        add(sidebar, navButton(Page.PROFILE), c, 0);
        JButton logout = navButton("Log out", RemixiconAL.LOGOUT_BOX_R_LINE, false);
        logout.addActionListener(e -> logout(logout));
        add(sidebar, logout, c, 4);
        return sidebar;
    }

    private static void add(JPanel panel, Component component, GridBagConstraints c, int top) {
        c.insets = new Insets(top, 0, 0, 0);
        panel.add(component, c);
        c.gridy++;
    }

    private static JSeparator separator() {
        JSeparator separator = new JSeparator();
        separator.setForeground(Theme.BORDER);
        return separator;
    }

    private JButton navButton(Page target) {
        JButton button = navButton(target.label(), target.icon(), target == page);
        button.addActionListener(e -> {
            if (target != page) {
                Navigator.go(this, target);
            }
        });
        return button;
    }

    private static JButton navButton(String text, Ikon icon, boolean selected) {
        JButton button = new JButton(text);
        button.setIcon(Ui.icon(icon, 19, selected ? Theme.PRIMARY : NAV_ICON));
        button.setIconTextGap(12);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 13.5f));
        button.putClientProperty(FlatClientProperties.STYLE, selected ? NAV_SELECTED_STYLE : NAV_STYLE);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(22, 28, 18, 28)));
        header.add(Ui.column(4, titleLabel, subtitleLabel), BorderLayout.WEST);

        JPanel user = new JPanel(new BorderLayout(10, 0));
        user.setOpaque(false);
        user.add(Badge.initials(Session.displayName(), 38), BorderLayout.WEST);
        user.add(Ui.column(1,
                Ui.label(Session.displayName(), Font.BOLD, 13.5f, Theme.TEXT),
                Ui.label(Session.isAdmin() ? "Administrator" : "Member", Font.PLAIN, 12f, Theme.MUTED)),
                BorderLayout.CENTER);
        JPanel right = Ui.transparent(new GridBagLayout());
        right.add(user);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void logout(JButton source) {
        if (!Dialogs.confirm(this, "Do you want to log out?")) {
            return;
        }
        String username = Session.username();
        AuthController controller = new AuthController();
        Async.run(source, () -> {
            controller.logout();
            return null;
        }, ignored -> Navigator.open(this, new LoginFrame(username)));
    }

    private void exitApplication() {
        Thread logout = new Thread(() -> new AuthController().logout());
        logout.setDaemon(true);
        logout.start();
        try {
            logout.join(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.exit(0);
    }
}
