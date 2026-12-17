package dev.frerot.moneylog.view;

import static dev.frerot.moneylog.view.component.Ui.spaced;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import dev.frerot.moneylog.controller.AuthController;
import dev.frerot.moneylog.util.Async;
import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.component.Ui;

public class OtpFrame extends AuthFrame {

    private final AuthController controller = new AuthController();
    private final String username;
    private final char[] password;
    private final JTextField codeField = Ui.textField("000000");
    private final JButton verifyButton = Ui.primaryButton("Verify and continue");
    private final JLabel sentTo = Ui.muted("");

    public OtpFrame(String username, char[] password, String maskedEmail) {
        super("Verify");
        this.username = username;
        this.password = password;

        codeField.setFont(Theme.font(Font.BOLD, 26f));
        codeField.setHorizontalAlignment(SwingConstants.CENTER);
        codeField.setPreferredSize(new Dimension(0, 56));
        ((AbstractDocument) codeField.getDocument()).setDocumentFilter(new DigitsFilter(6));
        showSentTo(maskedEmail);

        JButton resendLink = Ui.linkButton("Resend code");
        resendLink.addActionListener(e -> resend(resendLink));
        JButton backLink = Ui.linkButton("Back to sign in");
        backLink.addActionListener(e -> Navigator.open(this, new LoginFrame(username)));
        verifyButton.addActionListener(e -> verify());
        getRootPane().setDefaultButton(verifyButton);

        setForm(Ui.column(0,
                Ui.title("Check your email"),
                spaced(sentTo, 6),
                spaced(Ui.field("Verification code", codeField), 32),
                spaced(Ui.muted("The code expires in 5 minutes."), 10),
                spaced(verifyButton, 26),
                spaced(Ui.flow(FlowLayout.CENTER, 4, Ui.muted("Didn't get it?"), resendLink), 22),
                spaced(Ui.flow(FlowLayout.CENTER, 0, backLink), 6)), 360);
        codeField.requestFocusInWindow();
    }

    private void showSentTo(String maskedEmail) {
        sentTo.setText("<html>We sent a 6-digit code to <b>" + maskedEmail + "</b></html>");
    }

    private void verify() {
        String code = codeField.getText();
        Async.run(verifyButton,
                () -> controller.verifyOtp(username, code),
                session -> {
                    Arrays.fill(password, '\0');
                    Navigator.open(this, new DashboardFrame());
                },
                e -> {
                    codeField.selectAll();
                    codeField.requestFocusInWindow();
                    Dialogs.error(this, e);
                });
    }

    private void resend(JButton source) {
        Async.run(source,
                () -> controller.login(username, password),
                maskedEmail -> {
                    showSentTo(maskedEmail);
                    codeField.setText("");
                    Dialogs.info(this, "A new code was sent. Earlier codes no longer work.");
                });
    }

    private static final class DigitsFilter extends DocumentFilter {

        private final int max;

        DigitsFilter(int max) {
            this.max = max;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String digits = text == null ? "" : text.replaceAll("\\D", "");
            int room = max - (fb.getDocument().getLength() - length);
            if (digits.length() > room) {
                digits = digits.substring(0, Math.max(0, room));
            }
            super.replace(fb, offset, length, digits, attrs);
        }
    }
}
