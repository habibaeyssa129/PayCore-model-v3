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

/**
 * The shell of the application window: it owns the navigation bar, decides which
 * screen to show for each route, and hands the shared helpers to the screens.
 */
public class DashboardController extends UiBase {
    @FXML private VBox navBox;
    @FXML private Label roleLabel, screenTitle, accountLabel, userBadge;
    @FXML private StackPane contentHost;

    private HomeScreens home;
    private DepartmentsScreens departments;
    private PositionsScreens positions;
    private EmployeesScreens employees;
    private PayrollScreens payroll;
    private ReportScreens reports;
    private MyInfoScreens myInfo;

    public void setContext(MainApp app, PayrollManager manager) {
        this.app = app;
        this.manager = manager;
        pageTitleLabel = screenTitle;
        pageHost = contentHost;
        currentUser = manager.getCurrentUser();
        boolean admin = MainApp.isManager(currentUser);
        roleLabel.setText(admin ? "MANAGER" : "EMPLOYEE");
        accountLabel.setText("Welcome, " + currentUser.getName());
        userBadge.setText(currentUser.getUsername());
        home = new HomeScreens(this);
        departments = new DepartmentsScreens(this);
        positions = new PositionsScreens(this);
        employees = new EmployeesScreens(this);
        payroll = new PayrollScreens(this);
        reports = new ReportScreens(this);
        myInfo = new MyInfoScreens(this);
        buildNavigation(admin);
        navigate(admin ? "Dashboard" : "My Info");
    }

    private void buildNavigation(boolean admin) {
        navBox.getChildren().clear();
        String[] routes = admin
                ? new String[]{"Dashboard", "Departments", "Job Positions", "Employees", "Work Records", "Payroll", "Financial Reports", "Tax Summary", "Archive"}
                : new String[]{"My Info", "My Work Records", "My Payslips"};
        for (String route : routes) {
            Button item = new Button("  " + route);
            item.setMaxWidth(Double.MAX_VALUE);
            item.getStyleClass().add("nav-button");
            item.setOnAction(e -> navigate(route));
            navBox.getChildren().add(item);
        }
    }

    void navigate(String route) {
        if (managerOnly(route) && !requireManager(false)) { myInfo.showEmployeeInfo(); return; }
        for (Node n : navBox.getChildren()) if (n instanceof Button b) {
            b.getStyleClass().remove("nav-button-active");
            if (b.getText().trim().equals(route)) {
                b.getStyleClass().remove("nav-button");
                b.getStyleClass().add("nav-button-active");
            } else {
                b.getStyleClass().remove("nav-button-active");
                if (!b.getStyleClass().contains("nav-button")) b.getStyleClass().add("nav-button");
            }
        }
        switch (route) {
            case "Dashboard" -> home.showManagerHome();
            case "Departments" -> departments.showDepartments();
            case "Job Positions" -> positions.showPositions();
            case "Employees" -> employees.showEmployees();
            case "Work Records" -> employees.showWorkRecords();
            case "Payroll" -> payroll.showPayroll();
            case "Financial Reports" -> reports.showFinancialReports();
            case "Tax Summary" -> reports.showTaxSummary();
            case "Archive" -> payroll.showArchive();
            case "My Info" -> myInfo.showEmployeeInfo();
            case "My Work Records" -> myInfo.showMyWorkRecords();
            case "My Payslips" -> payroll.showMyPayslips();
            default -> myInfo.showEmployeeInfo();
        }
    }

    @FXML private void logoutAction() {
        try {
            app.logout();
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, "Logout", ex.getMessage());
        }
    }
}
