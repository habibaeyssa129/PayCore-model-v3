package org.example.db;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;

/**
 * Shows the database error in a window.
 *
 * This class is only loaded when the JavaFX application is the one that
 * failed to start. org.example.Main runs without JavaFX on the classpath
 * (java -cp target/classes), so it must never load this class; that is why
 * DatabaseErrorReporter calls it by name through reflection.
 */
public final class FxDatabaseErrorDialog {

    private FxDatabaseErrorDialog() {
    }

    /** Shows the dialog when called on the JavaFX thread. Returns true if it did. */
    public static boolean showIfPossible(String message) {
        if (!Platform.isFxApplicationThread()) {
            return false;
        }
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("PayCore");
        alert.setHeaderText("PayCore cannot start: the payroll database is not reachable");
        Label body = new Label(message);
        body.setWrapText(true);
        body.setMaxWidth(620);
        alert.getDialogPane().setContent(body);
        alert.getDialogPane().setPrefWidth(660);
        alert.showAndWait();
        return true;
    }
}
