package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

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

    private static final String NAV_STYLE = "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:9,16,9,16;"
            + "background:#FFFFFF; foreground:#4A4A5C; hoverBackground:#EFEFF4; pressedBackground:#E6E6EE";
    private static final String NAV_SELECTED_STYLE = "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0;"
            + "margin:9,16,9,16; background:#1E1E2A; foreground:#FFFFFF; hoverBackground:#2A2A38;"
            + "pressedBackground:#2A2A38";
    private static final String ROUND_STYLE = "arc:999; borderWidth:0; focusWidth:0; innerFocusWidth:0; margin:10,10,10,10;"
            + "background:#FFFFFF; hoverBackground:#EFEFF4; pressedBackground:#E6E6EE";

    private static final Color WINDOW = new Color(0xE9E9EE);
    private static final Color SHELL = new Color(0xF6F6F8);

    private final Page page;
    private final JPanel content = Ui.transparent(new BorderLayout());
    private final JPanel action = Ui.transparent(new GridBagLayout());
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;

    protected AppFrame(Page page, String title, String subtitle) {
        super("Money Log - " + page.label());
        this.page = page;
        this.titleLabel = Ui.label(title, Font.BOLD, 28f, Theme.TEXT);
        this.subtitleLabel = Ui.muted(subtitle);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(WINDOW);
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        RoundedPanel shell = new RoundedPanel(new BorderLayout(0, 18), SHELL, null, 32);
        shell.setBorder(BorderFactory.createEmptyBorder(16, 26, 20, 26));
        shell.add(buildTopBar(), BorderLayout.NORTH);

        JPanel main = Ui.transparent(new BorderLayout(0, 16));
        main.add(buildHeader(), BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        shell.add(main, BorderLayout.CENTER);
        root.add(shell);

        setContentPane(root);
        LogoMark.applyTo(this);
        setMinimumSize(new Dimension(1180, 780));
        setSize(1300, 860);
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

    protected void setHeaderAction(JComponent component) {
        action.removeAll();
        if (component != null) {
            action.add(component);
        }
        action.revalidate();
        action.repaint();
    }

    private JComponent buildTopBar() {
        JPanel bar = Ui.transparent(new BorderLayout(16, 0));
        JPanel logo = Ui.transparent(new GridBagLayout());
        logo.add(new Logo(Theme.TEXT, 18f));
        bar.add(logo, BorderLayout.WEST);

        JPanel nav = Ui.flow(FlowLayout.CENTER, 6);
        for (Page target : Page.values()) {
            if (target == Page.PROFILE || (target.adminOnly() && !Session.isAdmin())) {
                continue;
            }
            nav.add(navButton(target));
        }
        JPanel navHolder = Ui.transparent(new GridBagLayout());
        navHolder.add(nav);
        bar.add(navHolder, BorderLayout.CENTER);

        JButton profile = roundButton(Page.PROFILE.icon(), "My profile");
        profile.addActionListener(e -> go(Page.PROFILE));
        JButton logout = roundButton(RemixiconAL.LOGOUT_BOX_R_LINE, "Log out");
        logout.addActionListener(e -> logout(logout));

        Badge avatar = Badge.initials(Session.displayName(), Color.WHITE, Theme.PRIMARY, 40);
        avatar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        avatar.setToolTipText(Session.displayName());
        avatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JPopupMenu menu = userMenu(logout);
                menu.show(avatar, avatar.getWidth() - menu.getPreferredSize().width, avatar.getHeight() + 6);
            }
        });

        JPanel right = Ui.flow(FlowLayout.RIGHT, 8, profile, logout, avatar);
        JPanel rightHolder = Ui.transparent(new GridBagLayout());
        rightHolder.add(right);
        bar.add(rightHolder, BorderLayout.EAST);
        return bar;
    }

    private JPopupMenu userMenu(JButton logoutButton) {
        JPopupMenu menu = new JPopupMenu();
        JPanel head = Ui.transparent(new BorderLayout());
        head.setBorder(BorderFactory.createEmptyBorder(8, 12, 10, 12));
        head.add(Ui.column(2,
                Ui.label(Session.displayName(), Font.BOLD, 13.5f, Theme.TEXT),
                Ui.label("@" + Session.username() + "  ·  " + (Session.isAdmin() ? "Administrator" : "Member"),
                        Font.PLAIN, 12f, Theme.MUTED)));
        menu.add(head);
        menu.addSeparator();
        JMenuItem profile = new JMenuItem("My profile", Ui.icon(Page.PROFILE.icon(), 16, Theme.TEXT));
        profile.addActionListener(e -> go(Page.PROFILE));
        JMenuItem logout = new JMenuItem("Log out", Ui.icon(RemixiconAL.LOGOUT_BOX_R_LINE, 16, Theme.DANGER));
        logout.setForeground(Theme.DANGER);
        logout.addActionListener(e -> logout(logoutButton));
        menu.add(profile);
        menu.add(logout);
        return menu;
    }

    private JButton navButton(Page target) {
        boolean selected = target == page;
        JButton button = new JButton(target.label());
        if (selected) {
            button.setIcon(Ui.icon(target.icon(), 16, Color.WHITE));
            button.setIconTextGap(8);
        }
        button.setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 13f));
        button.putClientProperty(FlatClientProperties.STYLE, selected ? NAV_SELECTED_STYLE : NAV_STYLE);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> go(target));
        return button;
    }

    private static JButton roundButton(Ikon icon, String tooltip) {
        JButton button = new JButton(Ui.icon(icon, 18, Theme.TEXT));
        button.setToolTipText(tooltip);
        button.putClientProperty(FlatClientProperties.STYLE, ROUND_STYLE);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    protected void go(Page target) {
        if (target != page) {
            Navigator.go(this, target);
        }
    }

    private JComponent buildHeader() {
        JPanel header = Ui.transparent(new BorderLayout());
        header.add(Ui.column(4, titleLabel, subtitleLabel), BorderLayout.WEST);
        header.add(action, BorderLayout.EAST);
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
