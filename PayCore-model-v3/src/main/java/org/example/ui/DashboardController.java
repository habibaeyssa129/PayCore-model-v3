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

public class DashboardController {
    @FXML private VBox navBox;
    @FXML private Label roleLabel, screenTitle, accountLabel, userBadge;
    @FXML private StackPane contentHost;
    private MainApp app;
    private PayrollManager manager;
    private Employee currentUser;

    // =====================================================================
    // Setup and navigation
    // =====================================================================

    public void setContext(MainApp app, PayrollManager manager) {
        this.app = app;
        this.manager = manager;
        currentUser = manager.getCurrentUser();
        boolean admin = MainApp.isManager(currentUser);
        roleLabel.setText(admin ? "MANAGER" : "EMPLOYEE");
        accountLabel.setText("Welcome, " + currentUser.getName());
        userBadge.setText(currentUser.getUsername());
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

    private boolean managerOnly(String route) {
        return List.of("Dashboard", "Departments", "Job Positions", "Employees", "Work Records", "Payroll", "Financial Reports", "Tax Summary", "Archive").contains(route);
    }

    private boolean requireManager(boolean showMessage) {
        if (MainApp.isManager(manager == null ? null : manager.getCurrentUser())) return true;
        if (showMessage) alert(Alert.AlertType.ERROR, "Access denied", "Manager access is required for this action.");
        return false;
    }

    private void navigate(String route) {
        if (managerOnly(route) && !requireManager(false)) { showEmployeeInfo(); return; }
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
            case "Dashboard" -> showManagerHome();
            case "Departments" -> showDepartments();
            case "Job Positions" -> showPositions();
            case "Employees" -> showEmployees();
            case "Work Records" -> showWorkRecords();
            case "Payroll" -> showPayroll();
            case "Financial Reports" -> showFinancialReports();
            case "Tax Summary" -> showTaxSummary();
            case "Archive" -> showArchive();
            case "My Info" -> showEmployeeInfo();
            case "My Work Records" -> showMyWorkRecords();
            case "My Payslips" -> showMyPayslips();
            default -> showEmployeeInfo();
        }
    }

    @FXML private void logoutAction() {
        try {
            app.logout();
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, "Logout", ex.getMessage());
        }
    }

    // =====================================================================
    // Page layout
    // =====================================================================

    private void setPage(String title, String description, Node... nodes) {
        screenTitle.setText(title);
        Label h = new Label(title);
        h.getStyleClass().add("page-title");
        Label s = new Label(description);
        s.getStyleClass().add("page-subtitle");
        VBox body = new VBox(18, new VBox(5, h, s));
        body.getStyleClass().add("page-body");
        body.getChildren().addAll(nodes);
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        contentHost.getChildren().setAll(scroll);
    }

    private VBox stat(String title, String value, String note) {
        Label t = new Label(title.toUpperCase());
        t.getStyleClass().add("stat-label");
        Label v = new Label(value);
        v.getStyleClass().add("stat-value");
        Label n = new Label(note);
        n.getStyleClass().add("muted-text");
        VBox c = new VBox(9, t, v, n);
        c.getStyleClass().add("stat-card");
        c.setPadding(new javafx.geometry.Insets(18));
        c.setMinWidth(170);
        HBox.setHgrow(c, Priority.ALWAYS);
        return c;
    }

    // =====================================================================
    // Manager: Dashboard
    // =====================================================================

    private void showManagerHome() {
        if (!requireManager(false)) return;
        LocalDate now = LocalDate.now();
        HBox cards = new HBox(14,
                stat("Employees", String.valueOf(manager.getAllEmployees().size()), "Registered accounts"),
                stat("Departments", String.valueOf(manager.getDepartmentCount()), "Managed departments"),
                stat("Work records", String.valueOf(manager.getAllWorkRecords().size()), "Saved periods"),
                stat("Payrolls this month", String.valueOf(manager.getPayrollCount(now.getMonthValue(), now.getYear())), "Current period"));

        TableView<Payroll> table = table("No payroll has been processed yet.");
        table.getColumns().addAll(
                col("PAYROLL ID", p -> "" + p.getPayrollId(), 90),
                col("EMPLOYEE", Payroll::getEmployeeName, 180),
                col("PERIOD", p -> p.getMonth() + "/" + p.getYear(), 90),
                col("GROSS", p -> money(p.getGrossSalary()), 120),
                col("TAX", p -> money(p.getTaxAmount()), 110),
                col("NET", p -> money(p.getNetSalary()), 120));

        List<Payroll> recent = new ArrayList<>(manager.getAllPayrolls());
        recent.sort(Comparator.comparingInt(Payroll::getYear).thenComparingInt(Payroll::getMonth).reversed());
        table.setItems(FXCollections.observableArrayList(recent.subList(0, Math.min(8, recent.size()))));
        table.setPrefHeight(285);

        VBox activity = cardBox("Recent payroll activity", table);
        setPage("Dashboard", "Overview of your payroll operations", cards, activity);
    }

    // =====================================================================
    // Manager: Departments
    // =====================================================================

    private void showDepartments() {
        if (!requireManager(false)) return;
        TextField search = input("Search departments by name or ID");
        search.setMaxWidth(300);
        HBox actions = new HBox(9, search,
                primary("Add department", e -> addDepartment()),
                secondary("Update name", e -> editDepartment()),
                danger("Remove", e -> removeDepartment()));

        TableView<Department> table = table("No departments found.");
        table.getColumns().addAll(
                col("ID", d -> "" + d.getDeptId(), 90),
                col("DEPARTMENT NAME", Department::getDeptName, 250),
                col("EMPLOYEES", d -> "" + manager.countEmployeesInDepartment(d.getDeptId()), 110));

        ObservableList<Department> src = FXCollections.observableArrayList(manager.getAllDepartments());
        FilteredList<Department> view = new FilteredList<>(src, d -> true);
        search.textProperty().addListener((o, a, b) -> view.setPredicate(d ->
                b == null
                        || b.isBlank()
                        || d.getDeptName().toLowerCase().contains(b.trim().toLowerCase())
                        || ("" + d.getDeptId()).contains(b.trim())));

        table.setItems(view);
        setPage("Departments", "Add, search, rename, and manage departments", actions, table);
    }

    private void addDepartment() {
        if (!requireManager(true)) return;
        TextField id = input("Department ID"), name = input("Department name");
        GridPane g = form();
        row(g, 0, "Department ID", id);
        row(g, 1, "Name", name);
        if (!confirmForm("Add department", g)) return;
        try {
            manager.createDepartment(Integer.parseInt(id.getText().trim()), name.getText());
            refresh("Departments");
            success("Department added.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void editDepartment() {
        if (!requireManager(true)) return;
        Department d = selected(Department.class, "Select a department to update.");
        if (d == null) return;
        TextInputDialog dlg = new TextInputDialog(d.getDeptName());
        dlg.setTitle("Update department");
        dlg.setHeaderText("Rename department " + d.getDeptId());
        dlg.setContentText("Department name:");
        dlg.showAndWait().ifPresent(name ->
                runAction("Department updated.", () -> manager.updateDepartment(d.getDeptId(), name), "Departments"));
    }

    private void removeDepartment() {
        if (!requireManager(true)) return;
        Department d = selected(Department.class, "Select a department to remove.");
        if (d == null) return;
        if (confirm("Remove department", "Remove '" + d.getDeptName() + "'?"))
            runAction("Department removed.", () -> manager.removeDepartment(d.getDeptId()), "Departments");
    }

    // =====================================================================
    // Manager: Job positions
    // =====================================================================

    private void showPositions() {
        if (!requireManager(false)) return;
        HBox actions = new HBox(9,
                primary("Add position", e -> addPosition()),
                secondary("Update pay rates", e -> editPosition()),
                secondary("View details", e -> positionDetails()),
                danger("Remove", e -> removePosition()));

        TableView<JobPosition> table = table("No job positions found.");
        table.getColumns().addAll(
                col("ID", p -> "" + p.getPositionId(), 75),
                col("JOB TITLE", JobPosition::getTitle, 130),
                col("BASE SALARY", p -> money(p.getBaseSalary()), 130),
                col("HOURLY RATE", p -> money(p.getHourlyRate()), 125),
                col("ALLOWANCES", p -> money(p.getAllowances()), 125));
        table.setItems(FXCollections.observableArrayList(manager.getAllJobPositions()));

        Label note = new Label("Base salary is fixed at EGP 5,000 in JobPosition.");
        note.getStyleClass().add("muted-text");

        setPage("Job Positions", "Add job positions and manage their hourly rates", actions, table, note);
    }

    private void addPosition() {
        if (!requireManager(true)) return;
        TextField id = input("Position ID"), title = input("Job title"), hour = input("Hourly rate"), allow = input("Allowances");
        GridPane g = form();
        row(g, 0, "Position ID", id);
        row(g, 1, "Job title", title);
        row(g, 2, "Base salary", new Label("EGP 5,000 (fixed)"));
        row(g, 3, "Hourly rate", hour);
        row(g, 4, "Allowances", allow);
        if (!confirmForm("Add job position", g)) return;
        try {
            manager.createJobPosition(
                    Integer.parseInt(id.getText().trim()),
                    title.getText(),
                    Double.parseDouble(hour.getText().trim()),
                    Double.parseDouble(allow.getText().trim()));
            refresh("Job Positions");
            success("Job position added.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void editPosition() {
        if (!requireManager(true)) return;
        JobPosition p = selected(JobPosition.class, "Select a job position.");
        if (p == null) return;
        TextField hour = input("Hourly rate"), allow = input("Allowances");
        hour.setText("" + p.getHourlyRate());
        allow.setText("" + p.getAllowances());
        GridPane g = form();
        row(g, 0, "Position", new Label(p.getTitle() + " (#" + p.getPositionId() + ")"));
        row(g, 1, "Base salary", new Label(money(p.getBaseSalary()) + " (fixed)"));
        row(g, 2, "Hourly rate", hour);
        row(g, 3, "Allowances", allow);
        if (!confirmForm("Update position", g)) return;
        try {
            manager.updateJobPosition(
                    p.getPositionId(),
                    Double.parseDouble(hour.getText().trim()),
                    Double.parseDouble(allow.getText().trim()));
            refresh("Job Positions");
            success("Pay rates updated.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void positionDetails() {
        JobPosition p = selected(JobPosition.class, "Select a job position.");
        if (p != null)
            alert(Alert.AlertType.INFORMATION, "Position details",
                    "ID: " + p.getPositionId()
                            + "\nTitle: " + p.getTitle()
                            + "\nBase salary: " + money(p.getBaseSalary()) + " (fixed)\nHourly rate: " + money(p.getHourlyRate())
                            + "\nAllowances: " + money(p.getAllowances()));
    }

    private void removePosition() {
        if (!requireManager(true)) return;
        JobPosition p = selected(JobPosition.class, "Select a position to remove.");
        if (p != null && confirm("Remove job position", "Remove position #" + p.getPositionId() + "?"))
            runAction("Position removed.", () -> manager.removeJobPosition(p.getPositionId()), "Job Positions");
    }

    // =====================================================================
    // Manager: Employees
    // =====================================================================

    private void showEmployees() {
        if (!requireManager(false)) return;
        TextField search = input("Search by employee ID or name");
        search.setMaxWidth(255);
        HBox actions = new HBox(8, search,
                primary("Register employee", e -> registerEmployee()),
                secondary("Update", e -> updateEmployee()),
                secondary("Activate / deactivate", e -> toggleStatus()),
                danger("Remove", e -> removeEmployee()));

        TableView<Employee> table = table("No employees found.");
        table.getColumns().addAll(
                col("ID", e -> "" + e.getEmployeeId(), 75),
                col("FULL NAME", Employee::getName, 155),
                col("DEPARTMENT", e -> e.getDepartment().getDeptName(), 130),
                col("POSITION", e -> e.getAssignedPosition().getTitle(), 100),
                col("USERNAME", Employee::getUsername, 115),
                col("STATUS", e -> e.isActive() ? "Active" : "Inactive", 85));

        ObservableList<Employee> src = FXCollections.observableArrayList(manager.getAllEmployees());
        FilteredList<Employee> view = new FilteredList<>(src, e -> true);
        search.textProperty().addListener((o, a, b) -> view.setPredicate(e ->
                b == null
                        || b.isBlank()
                        || ("" + e.getEmployeeId()).contains(b.trim())
                        || e.getName().toLowerCase().contains(b.trim().toLowerCase())));

        table.setItems(view);
        setPage("Employees", "Register employee accounts and manage their information and status", actions, table);
    }

    private void registerEmployee() {
        if (!requireManager(true)) return;
        if (manager.getAllDepartments().isEmpty() || manager.getAllJobPositions().isEmpty()) {
            alert(Alert.AlertType.WARNING, "Setup needed", "Add a department and job position first.");
            return;
        }
        TextField id = input("Employee ID"), name = input("Full name"), age = input("Age"), username = input("Username"), password = input("Password");
        ComboBox<Department> dept = departmentBox();
        ComboBox<JobPosition> pos = positionBox();
        CheckBox active = new CheckBox("Account active");
        active.setSelected(true);

        GridPane g = form();
        row(g, 0, "Employee ID", id);
        row(g, 1, "Full name", name);
        row(g, 2, "Age", age);
        row(g, 3, "Department", dept);
        row(g, 4, "Job position", pos);
        row(g, 5, "Username", username);
        row(g, 6, "Password", password);
        row(g, 7, "Status", active);
        if (!confirmForm("Register employee", g)) return;
        try {
            manager.registerEmployee(
                    username.getText(),
                    password.getText(),
                    "Employee",
                    active.isSelected(),
                    Integer.parseInt(id.getText().trim()),
                    name.getText(),
                    dept.getValue(),
                    Integer.parseInt(age.getText().trim()),
                    pos.getValue());
            refresh("Employees");
            success("Employee account created. Provide the employee with their login credentials.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void updateEmployee() {
        if (!requireManager(true)) return;
        Employee e = selected(Employee.class, "Select an employee.");
        if (e == null) return;
        TextField name = input("Full name"), age = input("Age");
        name.setText(e.getName());
        age.setText("" + e.getAge());
        ComboBox<Department> dept = departmentBox();
        dept.setValue(e.getDepartment());
        ComboBox<JobPosition> pos = positionBox();
        pos.setValue(e.getAssignedPosition());

        GridPane g = form();
        row(g, 0, "Employee ID", new Label("" + e.getEmployeeId()));
        row(g, 1, "Username", new Label(e.getUsername()));
        row(g, 2, "Full name", name);
        row(g, 3, "Age", age);
        row(g, 4, "Department", dept);
        row(g, 5, "Job position", pos);
        if (!confirmForm("Update employee", g)) return;
        try {
            e.setName(name.getText());
            e.setAge(Integer.parseInt(age.getText().trim()));
            e.setDepartment(dept.getValue());
            e.promoteTo(pos.getValue());
            manager.updateEmployee(e);
            refresh("Employees");
            success("Employee information updated.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void toggleStatus() {
        if (!requireManager(true)) return;
        Employee e = selected(Employee.class, "Select an employee account.");
        if (e == null) return;
        if (manager.getCurrentUser() != null && e.getEmployeeId() == manager.getCurrentUser().getEmployeeId()) {
            error(new IllegalStateException("You cannot deactivate the account you are signed in with."));
            return;
        }
        e.setActive(!e.isActive());
        runAction("Account status updated.", () -> manager.updateEmployee(e), "Employees");
    }

    private void removeEmployee() {
        if (!requireManager(true)) return;
        Employee e = selected(Employee.class, "Select an employee to remove.");
        if (e == null) return;
        if (confirm("Remove employee", "Remove " + e.getName() + "? Existing history will be archived."))
            runAction("Employee removed and archived.", () -> manager.removeEmployee(e.getEmployeeId()), "Employees");
    }

    // =====================================================================
    // Manager: Work records
    // =====================================================================

    private void showWorkRecords() {
        if (!requireManager(false)) return;
        TableView<WorkRecord> t = workTable(false);
        setPage("Work Records", "Add and review monthly employee work records",
                new HBox(primary("Add work record", e -> addWorkRecord())), t);
    }

    private TableView<WorkRecord> workTable(boolean own) {
        TableView<WorkRecord> t = table(own ? "You do not have any work records yet." : "No work records found.");
        t.getColumns().addAll(
                col("RECORD ID", r -> "" + r.getRecordId(), 100),
                col("EMPLOYEE ID", r -> "" + r.getEmployeeId(), 100),
                col("EMPLOYEE", r -> {
                    Employee e = manager.findEmployee(r.getEmployeeId());
                    return e == null ? "Archived" : e.getName();
                }, 160),
                col("MONTH", r -> "" + r.getMonth(), 75),
                col("YEAR", r -> "" + r.getYear(), 75),
                col("HOURS", r -> "" + r.getHoursWorked(), 100));
        List<WorkRecord> records = own ? manager.getCurrentUser().getWorkHistory() : manager.getAllWorkRecords();
        t.setItems(FXCollections.observableArrayList(records));
        return t;
    }

    private void addWorkRecord() {
        if (!requireManager(true)) return;
        if (manager.getAllEmployees().isEmpty()) {
            alert(Alert.AlertType.WARNING, "No employees", "Register an employee first.");
            return;
        }
        ComboBox<Employee> emp = employeeBox();
        TextField id = input("Four-digit record ID");
        id.setText("" + manager.nextWorkRecordId());
        ComboBox<Integer> month = new ComboBox<>(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        month.setValue(LocalDate.now().getMonthValue());
        TextField year = input("Year"), hours = input("Hours worked");
        year.setText("" + LocalDate.now().getYear());

        GridPane g = form();
        row(g, 0, "Employee", emp);
        row(g, 1, "Record ID", id);
        row(g, 2, "Month", month);
        row(g, 3, "Year", year);
        row(g, 4, "Hours", hours);
        if (!confirmForm("Add work record", g)) return;
        try {
            Employee e = emp.getValue();
            WorkRecord r = new WorkRecord(
                    Integer.parseInt(id.getText().trim()),
                    e.getEmployeeId(),
                    month.getValue(),
                    Integer.parseInt(year.getText().trim()),
                    Double.parseDouble(hours.getText().trim()));
            manager.addWorkRecord(e.getEmployeeId(), r);
            refresh("Work Records");
            success("Work record saved.");
        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================================
    // Manager: Payroll
    // =====================================================================

    private void showPayroll() {
        if (!requireManager(false)) return;
        if (manager.getAllEmployees().isEmpty()) {
            setPage("Payroll", "Process payroll and review history", new Label("Register an employee first."));
            return;
        }
        ComboBox<Employee> emp = employeeBox();
        TextField year = input("Year");
        year.setText("" + LocalDate.now().getYear());
        ComboBox<Integer> month = new ComboBox<>(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        month.setValue(LocalDate.now().getMonthValue());

        CheckBox include = new CheckBox("Include a deduction");
        TextField type = input("Deduction type"), amount = input("Amount"), desc = input("Description");
        HBox period = new HBox(10, field("Employee", emp), field("Month", month), field("Year", year));
        HBox deductions = new HBox(10, field("Type", type), field("Amount", amount), field("Description", desc));
        deductions.visibleProperty().bind(include.selectedProperty());
        deductions.managedProperty().bind(include.selectedProperty());

        Button plain = primary("Process without deductions", e -> processPayroll(emp, month, year, null, null, null));
        Button with = secondary("Process with deduction", e -> processPayroll(emp, month, year, type, amount, desc));
        VBox panel = new VBox(12, new Label("Process payroll"), period, include, deductions, new HBox(9, plain, with));
        panel.getStyleClass().add("content-card");
        panel.setPadding(new javafx.geometry.Insets(18));

        TableView<Payroll> t = payrollTable(false);
        Runnable load = () -> {
            Employee e = emp.getValue();
            t.setItems(FXCollections.observableArrayList(e == null ? manager.getAllPayrolls() : e.getPayrollHistory()));
        };
        emp.valueProperty().addListener((o, a, b) -> load.run());
        load.run();

        setPage("Payroll", "Use PayrollManager to calculate and save employee payrolls", panel,
                new HBox(secondary("View selected payslip", e -> viewPayslip(t.getSelectionModel().getSelectedItem()))), t);
    }

    private void processPayroll(ComboBox<Employee> emp, ComboBox<Integer> month, TextField year, TextField type, TextField amount, TextField desc) {
        if (!requireManager(true)) return;
        try {
            Employee e = emp.getValue();
            if (e == null) throw new IllegalArgumentException("Select an employee.");
            int y = Integer.parseInt(year.getText().trim());
            Payroll p;
            if (type == null) p = manager.processPayroll(e.getEmployeeId(), month.getValue(), y);
            else {
                int id = 1;
                for (Payroll old : manager.getAllPayrolls())
                    for (Deduction d : old.getDeductions())
                        id = Math.max(id, d.getDeductionId() + 1);
                Deduction d = new Deduction(id, type.getText(), Double.parseDouble(amount.getText().trim()), desc.getText());
                p = manager.processPayroll(e.getEmployeeId(), month.getValue(), y, List.of(d));
            }
            refresh("Payroll");
            success("Payroll processed and saved.");
            showPayslip(p);
        } catch (Exception ex) {
            error(ex);
        }
    }

    // =====================================================================
    // Manager: Archive
    // =====================================================================

    private void showArchive() {
        if (!requireManager(false)) return;
        List<ArchivedEmployee> archived = manager.getArchivedEmployees();

        TableView<ArchivedEmployee> table = table("No employee has been removed yet.");
        table.getColumns().addAll(
                col("EMPLOYEE ID", a -> "" + a.employeeId(), 95),
                col("NAME", ArchivedEmployee::name, 160),
                col("USERNAME", ArchivedEmployee::username, 115),
                col("ROLE", ArchivedEmployee::role, 85),
                col("DEPARTMENT", a -> a.departmentName() == null ? "-" : a.departmentName(), 115),
                col("POSITION", a -> a.positionName() == null ? "-" : a.positionName(), 100),
                col("ARCHIVED AT", a -> a.archivedAt() == null ? "-"
                        : a.archivedAt().toLocalDate() + " " + String.format("%02d:%02d", a.archivedAt().getHour(), a.archivedAt().getMinute()), 150));
        table.setItems(FXCollections.observableArrayList(archived));
        table.setPrefHeight(190);

        TableView<ArchivedEmployee.ArchivedWorkRecord> records = table("Select an archived employee above.");
        records.getColumns().addAll(
                col("RECORD ID", r -> "" + r.recordId(), 100),
                col("MONTH", r -> "" + r.month(), 75),
                col("YEAR", r -> "" + r.year(), 75),
                col("HOURS", r -> "" + r.hoursWorked(), 95));
        records.setPrefHeight(130);

        TableView<ArchivedEmployee.ArchivedPayroll> payrolls = table("Select an archived employee above.");
        payrolls.getColumns().addAll(
                col("PAYROLL ID", p -> "" + p.payrollId(), 95),
                col("MONTH", p -> "" + p.month(), 70),
                col("YEAR", p -> "" + p.year(), 70),
                col("GROSS", p -> money(p.gross()), 110),
                col("TAX", p -> money(p.tax()), 100),
                col("DEDUCTIONS", p -> money(p.totalDeductions()), 110),
                col("NET SALARY", p -> money(p.net()), 110));
        payrolls.setPrefHeight(130);

        table.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            records.setItems(FXCollections.observableArrayList(selected == null ? List.of() : selected.workRecords()));
            payrolls.setItems(FXCollections.observableArrayList(selected == null ? List.of() : selected.payrolls()));
        });
        if (!archived.isEmpty()) table.getSelectionModel().selectFirst();

        setPage("Archive", "Employees who were removed, with the records kept for them. Read only.",
                cardBox("Archived employees", table),
                cardBox("Archived work records", records),
                cardBox("Archived payrolls", payrolls));
    }

    // =====================================================================
    // Manager: Reports
    // =====================================================================

    private void showFinancialReports() {
        if (!requireManager(false)) return;
        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("Monthly", "Annual"));
        type.setValue("Monthly");
        ComboBox<Integer> month = new ComboBox<>(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        month.setValue(LocalDate.now().getMonthValue());
        TextField year = input("Year");
        year.setText("" + LocalDate.now().getYear());
        month.disableProperty().bind(type.valueProperty().isEqualTo("Annual"));

        VBox result = new VBox(10);
        result.getStyleClass().add("content-card");
        result.setPadding(new javafx.geometry.Insets(20));

        Button generate = primary("Generate report", e -> {
            try {
                if (!requireManager(true)) return;
                int y = Integer.parseInt(year.getText().trim());
                FinancialReport r = type.getValue().equals("Monthly")
                        ? manager.generateMonthlyReport(month.getValue(), y)
                        : manager.generateAnnualReport(y);
                ReportGenerator report = r;
                TextArea text = new TextArea(report.generateReport());
                text.setEditable(false);
                text.setWrapText(true);
                text.setPrefRowCount(7);

                result.getChildren().setAll(
                        reportLine("Report ID", "" + r.getReportId()),
                        reportLine("Report type", r.getReportType()),
                        reportLine("Month", r.getReportType().equalsIgnoreCase("Monthly") ? "" + r.getMonth() : "—"),
                        reportLine("Year", "" + r.getYear()),
                        reportLine("Total gross salaries", money(r.getTotalGrossSalaries())),
                        reportLine("Total taxes", money(r.getTotalTaxes())),
                        reportLine("Total deductions", money(r.getTotalDeductions())),
                        reportLine("Total net salaries", money(r.getTotalNetSalaries())),
                        text);
            } catch (Exception ex) {
                error(ex);
            }
        });

        setPage("Financial Reports", "Generate monthly or annual totals from saved payrolls",
                new HBox(10, field("Report type", type), field("Month", month), field("Year", year), generate), result);
    }

    private void showTaxSummary() {
        if (!requireManager(false)) return;
        if (manager.getAllEmployees().isEmpty()) {
            setPage("Tax Summary", "Generate an employee tax summary by year", new Label("No employees are available."));
            return;
        }
        ComboBox<Employee> emp = employeeBox();
        TextField year = input("Year");
        year.setText("" + LocalDate.now().getYear());
        VBox result = new VBox(10);
        result.getStyleClass().add("content-card");
        result.setPadding(new javafx.geometry.Insets(20));

        Button generate = primary("Generate tax summary", e -> {
            try {
                if (!requireManager(true)) return;
                if (emp.getValue() == null) throw new IllegalArgumentException("Select an employee.");
                TaxSummary s = manager.generateTaxSummary(emp.getValue().getEmployeeId(), Integer.parseInt(year.getText().trim()));
                ReportGenerator report = s;
                TextArea text = new TextArea(report.generateReport());
                text.setEditable(false);
                text.setWrapText(true);
                text.setPrefRowCount(6);

                result.getChildren().setAll(
                        reportLine("Employee name", s.getEmployee().getName()),
                        reportLine("Year", "" + s.getYear()),
                        reportLine("Total gross income", money(s.getTotalGrossIncome())),
                        reportLine("Total tax paid", money(s.getTotalTaxPaid())),
                        text);
            } catch (Exception ex) {
                error(ex);
            }
        });

        setPage("Tax Summary", "Select an employee and year",
                new HBox(10, field("Employee", emp), field("Year", year), generate), result);
    }

    // =====================================================================
    // Employee screens
    // =====================================================================

    private void showEmployeeInfo() {
        Employee e = manager.getCurrentUser();
        if (!MainApp.isEmployee(e)) {
            if (MainApp.isManager(e)) showManagerHome();
            return;
        }
        VBox info = new VBox(14,
                reportLine("Employee ID", "" + e.getEmployeeId()),
                reportLine("Full name", e.getName()),
                reportLine("Age", "" + e.getAge()),
                reportLine("Department", e.getDepartment().getDeptName()),
                reportLine("Job position", e.getAssignedPosition().getTitle()),
                reportLine("Username", e.getUsername()),
                reportLine("Account status", e.isActive() ? "Active" : "Inactive"));
        info.getStyleClass().add("content-card");
        info.setPadding(new javafx.geometry.Insets(22));
        HBox actions = new HBox(10, secondary("Change password",
                a -> showChangePasswordDialog()));
        info.getChildren().add(actions);
        setPage("My Info", "Your employee account details", info);
    }

    private void showChangePasswordDialog() {
        Employee e = manager.getCurrentUser();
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
        if (contentHost.getScene() != null) {
            dialog.initOwner(contentHost.getScene().getWindow());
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
            manager.saveData();
            success("Your password has been changed.");
        } catch (Exception ex) {
            error(ex);
        }
    }


    private void showMyWorkRecords() {
        Employee e = manager.getCurrentUser();
        if (!MainApp.isEmployee(e)) {
            showEmployeeInfo();
            return;
        }
        setPage("My Work Records", "Only your saved work records are shown", workTable(true));
    }

    private void showMyPayslips() {
        Employee e = manager.getCurrentUser();
        if (!MainApp.isEmployee(e)) {
            showEmployeeInfo();
            return;
        }
        TableView<Payroll> t = payrollTable(true);
        t.setItems(FXCollections.observableArrayList(e.getPayrollHistory()));
        setPage("My Payslips", "Your payroll history",
                new HBox(secondary("View payslip details", a -> viewPayslip(t.getSelectionModel().getSelectedItem()))), t);
    }

    // =====================================================================
    // Payroll table and payslip
    // =====================================================================

    private TableView<Payroll> payrollTable(boolean employee) {
        TableView<Payroll> t = table(employee ? "You do not have any payslips yet." : "No payroll records found.");
        t.getColumns().addAll(
                col("PAYROLL ID", p -> "" + p.getPayrollId(), 88),
                col("MONTH", p -> "" + p.getMonth(), 70),
                col("YEAR", p -> "" + p.getYear(), 70),
                col("GROSS", p -> money(p.getGrossSalary()), 115),
                col("BONUS", p -> money(p.getBonusAmount()), 105),
                col("TAX", p -> money(p.getTaxAmount()), 100),
                col("DEDUCTIONS", p -> money(p.getTotalDeductions()), 112),
                col("NET SALARY", p -> money(p.getNetSalary()), 115));
        return t;
    }

    private void viewPayslip(Payroll p) {
        if (p == null) {
            alert(Alert.AlertType.INFORMATION, "Payslip", "Select a payslip first.");
            return;
        }
        showPayslip(p);
    }

    private void showPayslip(Payroll p) {
        TextArea area = new TextArea(p.generatePayslip() + "\nBonus: " + money(p.getBonusAmount()));
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(14);
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Payslip details");
        a.setHeaderText("Payroll #" + p.getPayrollId() + " · " + p.getEmployeeName());
        a.getDialogPane().setContent(area);
        a.getDialogPane().setPrefWidth(520);
        a.showAndWait();
    }

    // =====================================================================
    // Combo boxes
    // =====================================================================

    private ComboBox<Department> departmentBox() {
        ComboBox<Department> b = new ComboBox<>(FXCollections.observableArrayList(manager.getAllDepartments()));
        b.setPromptText("Select department");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    private ComboBox<JobPosition> positionBox() {
        ComboBox<JobPosition> b = new ComboBox<>(FXCollections.observableArrayList(manager.getAllJobPositions()));
        b.setPromptText("Select job position");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setConverter(new StringConverter<>() {
            public String toString(JobPosition p) { return p == null ? "" : p.getTitle() + " (#" + p.getPositionId() + ")"; }
            public JobPosition fromString(String s) { return null; }
        });
        return b;
    }

    private ComboBox<Employee> employeeBox() {
        ComboBox<Employee> b = new ComboBox<>(FXCollections.observableArrayList(manager.getAllEmployees()));
        b.setPromptText("Select employee");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setConverter(new StringConverter<>() {
            public String toString(Employee e) { return e == null ? "" : e.getName() + " (#" + e.getEmployeeId() + ")"; }
            public Employee fromString(String s) { return null; }
        });
        return b;
    }

    // =====================================================================
    // Form helpers
    // =====================================================================

    private TextField input(String prompt) {
        TextField t = new TextField();
        t.setPromptText(prompt);
        t.setMaxWidth(Double.MAX_VALUE);
        return t;
    }

    private Node field(String label, Node control) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        VBox box = new VBox(5, l, control);
        box.setMinWidth(125);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(12);
        g.setPadding(new javafx.geometry.Insets(8));
        return g;
    }

    private void row(GridPane g, int i, String label, Node control) {
        Label l = new Label(label);
        l.setMinWidth(125);
        g.add(l, 0, i);
        g.add(control, 1, i);
        if (control instanceof Region r) r.setMaxWidth(Double.MAX_VALUE);
        ColumnConstraints a = new ColumnConstraints();
        a.setMinWidth(125);
        ColumnConstraints b = new ColumnConstraints();
        b.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().setAll(a, b);
    }

    // =====================================================================
    // Dialogs and messages
    // =====================================================================

    private boolean confirmForm(String title, Node content) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(title);
        d.setHeaderText(title);
        d.getDialogPane().setContent(content);
        d.getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL, ButtonType.OK);
        d.getDialogPane().setMinWidth(430);
        if (contentHost.getScene() != null) d.initOwner(contentHost.getScene().getWindow());
        Optional<ButtonType> r = d.showAndWait();
        return r.isPresent() && r.get() == ButtonType.OK;
    }

    private boolean confirm(String title, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.CANCEL, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(title);
        return a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void alert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(title);
        if (contentHost.getScene() != null) a.initOwner(contentHost.getScene().getWindow());
        a.showAndWait();
    }

    private void error(Exception ex) {
        alert(Alert.AlertType.ERROR, "Could not complete action", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
    }

    private void success(String message) {
        alert(Alert.AlertType.INFORMATION, "Success", message);
    }

    private void runAction(String message, Runnable action, String page) {
        try {
            action.run();
            navigate(page);
            success(message);
        } catch (Exception ex) {
            error(ex);
        }
    }

    private void refresh(String page) {
        navigate(page);
    }

    // =====================================================================
    // Buttons
    // =====================================================================

    private Button primary(String text, javafx.event.EventHandler<javafx.event.ActionEvent> h) {
        Button b = new Button(text);
        b.getStyleClass().add("primary-button");
        b.setOnAction(h);
        return b;
    }

    private Button secondary(String text, javafx.event.EventHandler<javafx.event.ActionEvent> h) {
        Button b = new Button(text);
        b.getStyleClass().add("secondary-button");
        b.setOnAction(h);
        return b;
    }

    private Button danger(String text, javafx.event.EventHandler<javafx.event.ActionEvent> h) {
        Button b = new Button(text);
        b.getStyleClass().add("danger-button");
        b.setOnAction(h);
        return b;
    }

    // =====================================================================
    // Table helpers
    // =====================================================================

    private <T> TableView<T> table(String empty) {
        TableView<T> t = new TableView<>();
        Label p = new Label(empty);
        p.getStyleClass().add("muted-text");
        t.setPlaceholder(p);
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setPrefHeight(430);
        return t;
    }

    private <T> TableColumn<T, String> col(String name, Function<T, String> value, double width) {
        TableColumn<T, String> c = new TableColumn<>(name);
        c.setCellValueFactory(d -> new SimpleStringProperty(value.apply(d.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    private VBox cardBox(String title, Node body) {
        Label h = new Label(title);
        h.getStyleClass().add("section-title");
        VBox box = new VBox(12, h, body);
        box.getStyleClass().add("content-card");
        box.setPadding(new javafx.geometry.Insets(20));
        return box;
    }

    private HBox reportLine(String label, String value) {
        Label l = new Label(label);
        l.getStyleClass().add("muted-text");
        Label v = new Label(value);
        v.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new HBox(10, l, spacer, v);
    }

    private <T> T selected(Class<T> type, String message) {
        Node n = contentHost.lookup(".table-view");
        if (!(n instanceof TableView<?> t)) {
            alert(Alert.AlertType.INFORMATION, "Select a row", message);
            return null;
        }
        Object value = t.getSelectionModel().getSelectedItem();
        if (!type.isInstance(value)) {
            alert(Alert.AlertType.INFORMATION, "Select a row", message);
            return null;
        }
        return type.cast(value);
    }

    private String money(double value) {
        return String.format("EGP %,.2f", value);
    }
}
