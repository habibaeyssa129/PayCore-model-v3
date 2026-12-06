package org.example.ui;

import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.example.Employee;
import org.example.LoginResult;
import org.example.PayrollManager;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private CheckBox showPasswordCheckBox;
    @FXML private Label errorLabel;

    private MainApp app;

    public void setApp(MainApp app) {
        this.app = app;
        if (app.getPayrollManager().getAllEmployees().isEmpty()) {
            errorLabel.setText("No accounts are set up yet. Run the existing Main class once to initialize the Manager account.");
        }
    }

    @FXML
    private void initialize() {
        passwordField.textProperty().addListener((obs, oldValue, newValue) -> {
            if (!visiblePasswordField.getText().equals(newValue)) visiblePasswordField.setText(newValue);
        });
        visiblePasswordField.textProperty().addListener((obs, oldValue, newValue) -> {
            if (!passwordField.getText().equals(newValue)) passwordField.setText(newValue);
        });
    }

    @FXML
    private void togglePassword() {
        boolean show = showPasswordCheckBox.isSelected();
        visiblePasswordField.setText(passwordField.getText());
        passwordField.setManaged(!show);
        passwordField.setVisible(!show);
        visiblePasswordField.setManaged(show);
        visiblePasswordField.setVisible(show);
        if (show) visiblePasswordField.requestFocus(); else passwordField.requestFocus();
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = showPasswordCheckBox.isSelected() ? visiblePasswordField.getText() : passwordField.getText();
        if (username.isBlank() || password == null || password.isEmpty()) {
            errorLabel.setText("Enter both your username and password.");
            return;
        }
        PayrollManager manager = app.getPayrollManager();
        LoginResult result = manager.login(username, password);
        if (!result.isSuccess()) {
            errorLabel.setText(result.getMessage());
            return;
        }
        Employee user = result.getEmployee();
        if (!MainApp.isManager(user) && !MainApp.isEmployee(user)) {
            manager.logout();
            errorLabel.setText("This account has no supported role.");
            return;
        }
        try {
            app.openDashboard();
        } catch (Exception ex) {
            manager.logout();
            errorLabel.setText("Could not open the dashboard: " + ex.getMessage());
        }
    }
}
