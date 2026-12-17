package dev.frerot.moneylog.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import dev.frerot.moneylog.controller.UserController;
import dev.frerot.moneylog.controller.UserController.ProfileForm;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.exception.ValidationException;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Badge;
import dev.frerot.moneylog.view.component.RoundedPanel;
import dev.frerot.moneylog.view.component.Ui;

public class ProfileFrame extends AppFrame {

    private final UserController controller = new UserController();
    private final JTextField fullName = Ui.textField("Your full name", RemixiconAL.ACCOUNT_CIRCLE_LINE);
    private final JTextField phone = Ui.textField("07XXXXXXXX", RemixiconMZ.SMARTPHONE_LINE);
    private final JTextField currency = Ui.textField("RWF", RemixiconAL.EXCHANGE_DOLLAR_LINE);
    private final JTextField income = Ui.textField("0.00", RemixiconAL.COINS_LINE);
    private final JButton save = Ui.primaryButton("Save changes");

    public ProfileFrame() {
        super(Page.PROFILE, "My profile", "Your personal details and preferences");
        JLabel loading = Ui.muted("Loading your profile...");
        loading.setHorizontalAlignment(SwingConstants.CENTER);
        setContent(loading);
        save.addActionListener(e -> save());
        Async.run(loading, controller::me, this::render);
    }

    private static RoundedPanel card() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 16), Theme.SURFACE, null, 20);
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        return card;
    }

    private void render(UserDto user) {
        RoundedPanel about = card();
        about.setPreferredSize(new Dimension(340, 0));
        String name = user.fullName() == null || user.fullName().isBlank() ? user.username() : user.fullName();
        boolean admin = user.role() == Role.admin;
        JPanel head = Ui.column(10,
                Ui.flow(FlowLayout.LEFT, 0, Badge.initials(name, Color.WHITE, Theme.PRIMARY, 72)),
                Ui.label(name, Font.BOLD, 20f, Theme.TEXT),
                Ui.muted("@" + user.username()),
                Ui.flow(FlowLayout.LEFT, 6,
                        Ui.pill(admin ? "Administrator" : "Member", admin ? Theme.PRIMARY : Theme.TEXT,
                                admin ? Theme.PRIMARY_SOFT : new Color(0xF1F1F5), RemixiconMZ.SHIELD_USER_LINE),
                        Ui.pill(user.active() ? "Active" : "Deactivated", Theme.INCOME, Theme.INCOME_SOFT)));
        about.add(head, BorderLayout.NORTH);
        about.add(top(Ui.column(16,
                detail(RemixiconMZ.MAIL_LINE, "Email", user.email()),
                detail(RemixiconMZ.SMARTPHONE_LINE, "Phone", user.phone() == null ? "Not set" : user.phone()),
                detail(RemixiconAL.CALENDAR_LINE, "Member since",
                        user.createdAt() == null ? "-" : Formats.date(user.createdAt().toLocalDate())))),
                BorderLayout.CENTER);

        RoundedPanel form = card();
        form.add(Ui.column(4, Ui.heading("Personal details"),
                Ui.muted("Your name shows in the top bar; the currency is used for every amount.")),
                BorderLayout.NORTH);
        fullName.setText(user.fullName() == null ? "" : user.fullName());
        phone.setText(user.phone() == null ? "" : user.phone());
        currency.setText(user.currency() == null ? "RWF" : user.currency());
        income.setText(user.monthlyIncome() == null ? "" : user.monthlyIncome().toPlainString());
        JPanel fields = Ui.column(14,
                Ui.field("Full name", fullName),
                Ui.row(12, Ui.field("Phone (optional)", phone), Ui.field("Currency", currency)),
                Ui.field("Monthly income (optional)", income),
                Ui.muted("<html>Your username and email can't be changed here.</html>"));
        JPanel body = Ui.transparent(new BorderLayout());
        body.add(fields, BorderLayout.NORTH);
        form.add(body, BorderLayout.CENTER);
        form.add(Ui.flow(FlowLayout.RIGHT, 0, save), BorderLayout.SOUTH);

        JPanel root = Ui.transparent(new BorderLayout(20, 0));
        root.add(about, BorderLayout.WEST);
        JPanel right = Ui.transparent(new BorderLayout());
        right.add(form, BorderLayout.NORTH);
        root.add(right, BorderLayout.CENTER);
        setContent(root);
        getRootPane().setDefaultButton(save);
    }

    private static JComponent top(JComponent component) {
        JPanel holder = Ui.transparent(new BorderLayout());
        holder.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(20, 0, 0, 0)));
        holder.add(component, BorderLayout.NORTH);
        return holder;
    }

    private static JComponent detail(Ikon icon, String label, String value) {
        JPanel row = Ui.transparent(new BorderLayout(12, 0));
        RoundedPanel box = new RoundedPanel(new GridBagLayout(), new Color(0xF1F1F5), null, 12);
        box.setPreferredSize(new Dimension(36, 36));
        box.add(new JLabel(Ui.icon(icon, 16, Theme.TEXT)));
        row.add(box, BorderLayout.WEST);
        row.add(Ui.column(2, Ui.label(label, Font.PLAIN, 12f, Theme.MUTED),
                Ui.label(value, Font.BOLD, 13.5f, Theme.TEXT)), BorderLayout.CENTER);
        return row;
    }

    private void save() {
        ProfileForm form;
        try {
            form = controller.profile(fullName.getText(), phone.getText(), currency.getText(), income.getText());
        } catch (ValidationException e) {
            Dialogs.error(this, e);
            return;
        }
        Async.run(save, () -> controller.saveProfile(form), user -> {
            Dialogs.info(this, "Your profile was updated.");
            Navigator.open(this, new ProfileFrame());
        });
    }
}
