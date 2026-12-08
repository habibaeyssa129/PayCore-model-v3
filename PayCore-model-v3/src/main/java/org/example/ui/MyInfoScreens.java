package org.example.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.util.StringConverter;
import org.example.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

final class MyInfoScreens {
    private final UiBase ui;

    MyInfoScreens(UiBase ui) {
        this.ui = ui;
    }

    void showEmployeeInfo() {
        Employee e = ui.manager.getCurrentUser();
        if (!MainApp.isEmployee(e)) {
            if (MainApp.isManager(e)) ui.navigate("Dashboard");
            return;
        }
        VBox info = new VBox(14,
                ui.reportLine("Employee ID", "" + e.getEmployeeId()),
                ui.reportLine("Full name", e.getName()),
                ui.reportLine("Age", "" + e.getAge()),
                ui.reportLine("Department", e.getDepartment().getDeptName()),
                ui.reportLine("Job position", e.getAssignedPosition().getTitle()),
                ui.reportLine("Username", e.getUsername()),
                ui.reportLine("Account status", e.isActive() ? "Active" : "Inactive"));
        info.getStyleClass().add("content-card");
        info.setPadding(new javafx.geometry.Insets(22));
        HBox actions = new HBox(10, ui.secondary("Change password",
                a -> showChangePasswordDialog()));
        info.getChildren().add(actions);
        ui.setPage("My Info", "Your employee account details", info);
    }

    void showChangePasswordDialog() {
        Employee e = ui.manager.getCurrentUser();
        if (e == null) { return; }

        PasswordField currentPass = new PasswordField();
        currentPass.setPromptText("Current password");
        PasswordField newPass = new PasswordField();
        newPass.setPromptText("New password (8+ chars, capital, digit, symbol)");
        PasswordField confirmPass = new PasswordField();
        confirmPass.setPromptText("Repeat the new password");

        VBox box = new VBox(10, currentPass, newPass, confirmPass);
        box.setPadding(new javafx.geometry.Insets(16));

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change password");
        dialog.setHeaderText("Enter your current password, then the new one");
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);
        if (ui.pageHost.getScene() != null) {
            dialog.initOwner(ui.pageHost.getScene().getWindow());
        }

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            if (!e.verifyPassword(currentPass.getText())) {
                throw new IllegalArgumentException("The current password is not correct.");
            }
            if (!newPass.getText().equals(confirmPass.getText())) {
                throw new IllegalArgumentException("The two new passwords do not match.");
            }
            e.changePassword(newPass.getText());
            ui.manager.saveData();
            ui.success("Your password has been changed.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void showMyWorkRecords() {
        Employee e = ui.manager.getCurrentUser();
        if (!MainApp.isEmployee(e)) {
            ui.navigate("My Info");
            return;
        }
        ui.setPage("My Work Records", "Only your saved work records are shown", ui.workTable(true));
    }
}
