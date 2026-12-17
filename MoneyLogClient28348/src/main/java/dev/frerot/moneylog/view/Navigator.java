package dev.frerot.moneylog.view;

import java.awt.Frame;
import java.awt.Window;

import javax.swing.JFrame;

import dev.frerot.moneylog.util.Dialogs;

public final class Navigator {

    private Navigator() {
    }

    public static void open(JFrame from, JFrame to) {
        if (from instanceof AppFrame && to instanceof AppFrame) {
            to.setBounds(from.getBounds());
            to.setExtendedState(from.getExtendedState());
        } else {
            to.setLocationRelativeTo(from);
        }
        to.setVisible(true);
        from.dispose();
    }

    public static void go(JFrame from, Page page) {
        JFrame target = switch (page) {
            case DASHBOARD -> new DashboardFrame();
            case ACCOUNTS -> new AccountFrame();
            case TRANSACTIONS -> new TransactionFrame();
            case BUDGETS -> new BudgetFrame();
            case CATEGORIES -> new CategoryFrame();
            case USERS -> new UserManagementFrame();
            case PROFILE -> new ProfileFrame();
            case REPORTS -> null;
        };
        if (target == null) {
            Dialogs.info(from, page.label() + " is coming next.");
            return;
        }
        open(from, target);
    }

    public static void toLogin() {
        LoginFrame login = new LoginFrame("");
        login.setVisible(true);
        for (Window window : Frame.getWindows()) {
            if (window != login && window.isDisplayable()) {
                window.dispose();
            }
        }
    }
}
