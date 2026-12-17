package dev.frerot.moneylog.util;

import java.awt.Component;
import java.rmi.ConnectException;
import java.rmi.ConnectIOException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.UnknownHostException;

import javax.swing.JOptionPane;

import dev.frerot.moneylog.exception.MoneyLogException;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;

public final class Dialogs {

    private static Runnable sessionExpiredHandler = () -> {
    };

    private Dialogs() {
    }

    public static void onSessionExpired(Runnable handler) {
        sessionExpiredHandler = handler;
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Money Log", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Money Log", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Money Log", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void error(Component parent, Exception e) {
        JOptionPane.showMessageDialog(parent, friendly(e), "Money Log", JOptionPane.ERROR_MESSAGE);
        if (e instanceof UnauthorizedAccessException && e.getMessage().contains("log in again")
                && Session.isActive()) {
            Session.clear();
            sessionExpiredHandler.run();
        }
    }

    public static String friendly(Exception e) {
        if (e instanceof MoneyLogException) {
            return e.getMessage();
        }
        if (e instanceof ConnectException || e instanceof ConnectIOException || e instanceof UnknownHostException
                || e instanceof NotBoundException) {
            ServerConnection.reset();
            return "Cannot reach the Money Log server at " + ServerConnection.HOST + ":" + ServerConnection.PORT
                    + ".\nMake sure the server is running, then try again.";
        }
        if (e instanceof RemoteException) {
            ServerConnection.reset();
            return "The server could not complete the request. Please try again.";
        }
        return "Something went wrong: " + e.getMessage();
    }
}
