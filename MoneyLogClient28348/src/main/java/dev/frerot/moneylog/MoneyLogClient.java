package dev.frerot.moneylog;

import javax.swing.SwingUtilities;

import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.LoginFrame;
import dev.frerot.moneylog.view.Navigator;

public class MoneyLogClient {

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Money Log");
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            Dialogs.onSessionExpired(Navigator::toLogin);
            new LoginFrame("").setVisible(true);
        });
    }
}
