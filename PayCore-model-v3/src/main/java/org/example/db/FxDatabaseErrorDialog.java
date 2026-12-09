package org.example.db;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;

public final class FxDatabaseErrorDialog {

    private FxDatabaseErrorDialog() {
    }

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
