package org.example.db;

import java.util.concurrent.atomic.AtomicBoolean;

public final class DatabaseErrorReporter {

    private static final String DIALOG_CLASS = "org.example.db.FxDatabaseErrorDialog";
    private static final AtomicBoolean ALREADY_REPORTED = new AtomicBoolean(false);

    private DatabaseErrorReporter() {
    }

    public static void reportStartupFailure(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        if (!ALREADY_REPORTED.compareAndSet(false, true)) {
            return;
        }
        if (showDialog(message)) {
            return;
        }
        System.err.println(message);
    }

    private static boolean showDialog(String message) {
        try {
            Class<?> dialog = Class.forName(DIALOG_CLASS);
            Object shown = dialog.getMethod("showIfPossible", String.class).invoke(null, message);
            return Boolean.TRUE.equals(shown);
        } catch (Throwable notAvailable) {
            // No JavaFX, or the toolkit is not running: use the console.
            return false;
        }
    }
}
