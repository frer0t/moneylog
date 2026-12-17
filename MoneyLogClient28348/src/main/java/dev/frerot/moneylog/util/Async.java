package dev.frerot.moneylog.util;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public final class Async {

    @FunctionalInterface
    public interface Call<T> {
        T call() throws Exception;
    }

    private Async() {
    }

    public static <T> void run(Component source, Call<T> call, Consumer<T> onSuccess) {
        run(source, call, onSuccess, e -> Dialogs.error(source, e));
    }

    public static <T> void run(Component source, Call<T> call, Consumer<T> onSuccess, Consumer<Exception> onError) {
        Window window = source == null ? null : SwingUtilities.getWindowAncestor(source);
        boolean button = source instanceof AbstractButton;
        if (button) {
            source.setEnabled(false);
        }
        if (window != null) {
            window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return call.call();
            }

            @Override
            protected void done() {
                if (button) {
                    source.setEnabled(true);
                }
                if (window != null) {
                    window.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    onError.accept(cause instanceof Exception ex ? ex : new Exception(cause));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
