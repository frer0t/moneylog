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
import dev.frerot.moneylog.view.component.Ui;

public class LoginFrame extends AuthFrame {

    private final AuthController controller = new AuthController();
    private final JTextField usernameField = Ui.textField("Username", RemixiconMZ.USER_LINE);
    private final JPasswordField passwordField = Ui.passwordField("Password", RemixiconAL.LOCK_LINE);
    private final JButton signInButton = Ui.primaryButton("Log in");

    public LoginFrame(String username) {
        super("Sign in");
        usernameField.setText(username == null ? "" : username);

        JButton registerLink = Ui.linkButton("Sign up");
        registerLink.addActionListener(e -> Navigator.open(this, new RegisterFrame()));
        signInButton.addActionListener(e -> signIn());
        getRootPane().setDefaultButton(signInButton);

        setForm(Ui.column(0,
                Ui.title("Welcome back!"),
                spaced(Ui.muted("Sign in to keep managing your money"), 8),
                spaced(usernameField, 30),
                spaced(passwordField, 14),
                spaced(signInButton, 26),
                spaced(Ui.flow(FlowLayout.CENTER, 4, Ui.muted("Don't have an account?"), registerLink), 22)), 360);

        if (usernameField.getText().isEmpty()) {
            usernameField.requestFocusInWindow();
        } else {
            passwordField.requestFocusInWindow();
        }
    }

    private void signIn() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        Async.run(signInButton,
                () -> controller.login(username, password),
                maskedEmail -> Navigator.open(this, new OtpFrame(username, password, maskedEmail)));
    }
}
