package org.example.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.Bonus;
import org.example.Employee;
import org.example.PayrollManager;
import org.example.TaxCalculator;

public class MainApp extends Application {
    private PayrollManager payrollManager;
    private Stage stage;

    @Override
    public void start(Stage stage) throws Exception {
        this.stage = stage;
        payrollManager = new PayrollManager(new TaxCalculator(), new Bonus());
        payrollManager.enablePersistence("data");
        showLogin();
        stage.setTitle("PayCore | Payroll Management");
        stage.setMinWidth(1000);
        stage.setMinHeight(680);
        stage.show();
    }

    public PayrollManager getPayrollManager() { return payrollManager; }

    public void showLogin() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/auth/Login.fxml"));
        Scene scene = new Scene(loader.load());
        LoginController controller = loader.getController();
        controller.setApp(this);
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    public void openDashboard() throws Exception {
        Employee user = payrollManager.getCurrentUser();
        if (user == null || (!isManager(user) && !isEmployee(user))) {
            payrollManager.logout();
            showLogin();
            return;
        }
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/manager/Dashboard.fxml"));
        Scene scene = new Scene(loader.load());
        DashboardController controller = loader.getController();
        controller.setContext(this, payrollManager);
        stage.setScene(scene);
        stage.centerOnScreen();
    }

    public static boolean isManager(Employee employee) {
        return employee != null && "Manager".equalsIgnoreCase(employee.getRole());
    }

    public static boolean isEmployee(Employee employee) {
        return employee != null && "Employee".equalsIgnoreCase(employee.getRole());
    }

    public void logout() throws Exception {
        payrollManager.logout();
        showLogin();
    }

    public static void main(String[] args) { launch(args); }
}
