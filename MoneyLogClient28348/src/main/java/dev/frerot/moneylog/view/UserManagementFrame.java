package dev.frerot.moneylog.view;

import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;

import dev.frerot.moneylog.controller.UserController;
import dev.frerot.moneylog.dto.UserDto;
import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Formats;
import dev.frerot.moneylog.util.Session;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Option;
import dev.frerot.moneylog.view.component.Ui;

public class UserManagementFrame extends CrudFrame<UserDto> {

    private final UserController controller = new UserController();
    private final JLabel username = value();
    private final JLabel email = value();
    private final JLabel phone = value();
    private final JLabel joined = value();
    private final JComboBox<Option<Role>> role = Ui.combo();
    private final JComboBox<Option<Boolean>> status = Ui.combo();
    private final JComponent selfNote = Ui.column(6,
            Ui.muted("<html>This is your own account. Your role and access can't be changed here. "
                    + "Edit your details on your profile.</html>"),
            Ui.flow(FlowLayout.LEFT, 0, profileLink()));

    public UserManagementFrame() {
        super(Page.USERS, "Users", "Manage roles and access for everyone using Money Log", "user");
        role.addItem(new Option<>(Role.user, "Member"));
        role.addItem(new Option<>(Role.admin, "Administrator"));
        status.addItem(new Option<>(true, "Active"));
        status.addItem(new Option<>(false, "Deactivated"));
        start();
    }

    private JButton profileLink() {
        JButton link = Ui.linkButton("Open my profile");
        link.addActionListener(e -> go(Page.PROFILE));
        return link;
    }

    private static boolean isSelf(UserDto u) {
        return u != null && u.id().equals(Session.userId());
    }

    private static JLabel value() {
        return Ui.label("-", Font.BOLD, 13.5f, Theme.TEXT);
    }

    @Override
    protected boolean canCreate() {
        return false;
    }

    @Override
    protected boolean canEdit(UserDto u) {
        return !isSelf(u);
    }

    @Override
    protected boolean canDelete() {
        return false;
    }

    @Override
    protected Column[] columns() {
        return new Column[] {
                new Column("Username", 120, Kind.TEXT),
                new Column("Full name", 160, Kind.TEXT),
                new Column("Email", 210, Kind.TEXT),
                new Column("Role", 120, Kind.STATUS),
                new Column("Status", 110, Kind.STATUS),
                new Column("Joined", 110, Kind.DATE) };
    }

    @Override
    protected Object[] row(UserDto u) {
        boolean admin = u.role() == Role.admin;
        return new Object[] { u.username(), u.fullName() == null ? "-" : u.fullName(), u.email(),
                new Status(admin ? "Administrator" : "Member", admin ? Theme.PRIMARY : Theme.MUTED,
                        admin ? Theme.PRIMARY_SOFT : Theme.BACKGROUND),
                new Status(u.active() ? "Active" : "Deactivated", u.active() ? Theme.INCOME : Theme.DANGER,
                        u.active() ? Theme.INCOME_SOFT : Theme.DANGER_SOFT),
                u.createdAt() == null ? null : u.createdAt().toLocalDate() };
    }

    @Override
    protected Async.Call<List<UserDto>> fetchCall() {
        return controller::list;
    }

    @Override
    protected JComponent form() {
        return fields(
                Ui.column(4, Ui.muted("Username"), username),
                Ui.column(4, Ui.muted("Email"), email),
                Ui.row(10, Ui.column(4, Ui.muted("Phone"), phone), Ui.column(4, Ui.muted("Joined"), joined)),
                Ui.field("Role", role),
                Ui.field("Access", status),
                selfNote);
    }

    @Override
    protected void fill(UserDto u) {
        username.setText("@" + u.username());
        email.setText(u.email());
        phone.setText(u.phone() == null ? "-" : u.phone());
        joined.setText(u.createdAt() == null ? "-" : Formats.date(u.createdAt().toLocalDate()));
        select(role, u.role());
        select(status, u.active());
        boolean self = isSelf(u);
        role.setEnabled(!self);
        status.setEnabled(!self);
        selfNote.setVisible(self);
    }

    @Override
    protected void resetForm() {
        for (JLabel label : List.of(username, email, phone, joined)) {
            label.setText("-");
        }
        role.setSelectedIndex(0);
        status.setSelectedIndex(0);
        role.setEnabled(false);
        status.setEnabled(false);
        selfNote.setVisible(false);
    }

    @Override
    protected Async.Call<?> saveCall(UserDto existing) {
        Role newRole = value(role);
        boolean active = Boolean.TRUE.equals(value(status));
        return () -> controller.apply(existing, newRole, active);
    }

    @Override
    protected Async.Call<?> deleteCall(UserDto u) {
        return () -> null;
    }

    @Override
    protected String describe(UserDto u) {
        return "@" + u.username();
    }
}
