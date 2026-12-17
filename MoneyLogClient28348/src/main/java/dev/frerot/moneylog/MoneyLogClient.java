package dev.frerot.moneylog;

import javax.swing.SwingUtilities;

import dev.frerot.moneylog.util.Dialogs;
import dev.frerot.moneylog.util.Theme;
import dev.frerot.moneylog.view.LoginFrame;
import dev.frerot.moneylog.view.Navigator;
import dev.frerot.moneylog.view.component.LogoMark;

public class MoneyLogClient {

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Money Log");
        System.setProperty("log4j2.loggerContextFactory", "org.apache.logging.log4j.simple.SimpleLoggerContextFactory");
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            LogoMark.installAppIcon();
            Dialogs.onSessionExpired(Navigator::toLogin);
            new LoginFrame("").setVisible(true);
        });
    }
}
