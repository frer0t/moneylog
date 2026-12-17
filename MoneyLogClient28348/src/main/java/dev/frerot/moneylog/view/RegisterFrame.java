package dev.frerot.moneylog.view;

import static dev.frerot.moneylog.view.component.Ui.spaced;

import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import dev.frerot.moneylog.controller.AuthController;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.view.component.Ui;

public class RegisterFrame extends AuthFrame {

    private final AuthController controller = new AuthController();
    private final JTextField fullNameField = Ui.textField("Jane Doe");
    private final JTextField usernameField = Ui.textField("jane.doe");
    private final JTextField emailField = Ui.textField("jane@example.com");
    private final JTextField phoneField = Ui.textField("07XXXXXXXX (optional)");
    private final JPasswordField passwordField = Ui.passwordField("At least 8 characters");
    private final JPasswordField confirmField = Ui.passwordField("Repeat password");
    private final JButton createButton = Ui.primaryButton("Create account");

    public RegisterFrame() {
        super("Create account");

        JButton signInLink = Ui.linkButton("Sign in");
        signInLink.addActionListener(e -> Navigator.open(this, new LoginFrame("")));
        createButton.addActionListener(e -> register());
        getRootPane().setDefaultButton(createButton);

        setForm(Ui.column(0,
                Ui.title("Create your account"),
                spaced(Ui.muted("It takes less than a minute"), 6),
                spaced(Ui.row(16, Ui.field("Full name", fullNameField), Ui.field("Username", usernameField)), 28),
                spaced(Ui.row(16, Ui.field("Email", emailField), Ui.field("Phone", phoneField)), 16),
                spaced(Ui.row(16, Ui.field("Password", passwordField), Ui.field("Confirm password", confirmField)),
                        16),
                spaced(Ui.muted("Use upper and lower case letters, a digit and a symbol."), 10),
                spaced(createButton, 24),
                spaced(Ui.flow(FlowLayout.CENTER, 4, Ui.muted("Already have an account?"), signInLink), 20)), 480);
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
