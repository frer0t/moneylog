package dev.frerot.moneylog.view;

import static dev.frerot.moneylog.view.component.Ui.spaced;

import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

import dev.frerot.moneylog.controller.AuthController;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.view.component.Ui;

public class RegisterFrame extends AuthFrame {

    private final AuthController controller = new AuthController();
    private final JTextField fullNameField = Ui.textField("Full name", RemixiconAL.ACCOUNT_CIRCLE_LINE);
    private final JTextField usernameField = Ui.textField("Username", RemixiconMZ.USER_LINE);
    private final JTextField emailField = Ui.textField("Email address", RemixiconMZ.MAIL_LINE);
    private final JTextField phoneField = Ui.textField("Phone (optional)", RemixiconMZ.SMARTPHONE_LINE);
    private final JPasswordField passwordField = Ui.passwordField("Password", RemixiconAL.LOCK_LINE);
    private final JPasswordField confirmField = Ui.passwordField("Confirm password", RemixiconAL.LOCK_LINE);
    private final JButton createButton = Ui.primaryButton("Create account");

    public RegisterFrame() {
        super("Create account");

        JButton signInLink = Ui.linkButton("Log in");
        signInLink.addActionListener(e -> Navigator.open(this, new LoginFrame("")));
        createButton.addActionListener(e -> register());
        getRootPane().setDefaultButton(createButton);

        setForm(Ui.column(0,
                Ui.title("Create your account"),
                spaced(Ui.muted("It takes less than a minute"), 6),
                spaced(fullNameField, 28),
                spaced(Ui.row(14, usernameField, phoneField), 14),
                spaced(emailField, 14),
                spaced(Ui.row(14, passwordField, confirmField), 14),
                spaced(Ui.muted("8+ characters with upper and lower case letters, a digit and a symbol."), 10),
                spaced(createButton, 24),
                spaced(Ui.flow(FlowLayout.CENTER, 4, Ui.muted("Already have an account?"), signInLink), 20)), 420);
        fullNameField.requestFocusInWindow();
    }

    private void register() {
        String fullName = fullNameField.getText();
        String username = usernameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        char[] password = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();
        Async.run(createButton,
                () -> controller.register(fullName, username, email, phone, password, confirm),
                user -> {
                    Dialogs.info(this, "Your account is ready. Sign in to continue.");
                    Navigator.open(this, new LoginFrame(user.username()));
                });
    }
}
