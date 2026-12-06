package org.example.db;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Shows a database failure in a way a person can read.
 *
 * When the JavaFX application is starting, the message appears in a dialog
 * on screen. When the console entry point (org.example.Main) is running
 * there is no window and no JavaFX on the classpath, so the same text goes
 * to the terminal.
 *
 * Without this, a failed connection during start-up leaves no window at
 * all: JavaFX only prints the stack trace and exits.
 *
 * This class deliberately imports no JavaFX classes. It reaches the dialog
 * class by name, so the console path keeps working when JavaFX is absent.
 */
public final class DatabaseErrorReporter {

    private static final String DIALOG_CLASS = "org.example.db.FxDatabaseErrorDialog";
    private static final AtomicBoolean ALREADY_REPORTED = new AtomicBoolean(false);

    private DatabaseErrorReporter() {
    }

    /** Reports the first start-up failure once; later calls are ignored. */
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
