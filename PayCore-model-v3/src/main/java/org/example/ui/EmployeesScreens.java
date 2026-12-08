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

final class EmployeesScreens {
    private final UiBase ui;

    EmployeesScreens(UiBase ui) {
        this.ui = ui;
    }

    void showEmployees() {
        if (!ui.requireManager(false)) return;
        TextField search = ui.input("Search by employee ID or name");
        search.setMaxWidth(255);
        HBox actions = new HBox(8, search,
                ui.primary("Register employee", e -> registerEmployee()),
                ui.secondary("Update", e -> updateEmployee()),
                ui.secondary("Activate / deactivate", e -> toggleStatus()),
                ui.danger("Remove", e -> removeEmployee()));

        TableView<Employee> table = ui.table("No employees found.");
        table.getColumns().addAll(
                ui.col("ID", e -> "" + e.getEmployeeId(), 75),
                ui.col("FULL NAME", Employee::getName, 155),
                ui.col("DEPARTMENT", e -> e.getDepartment().getDeptName(), 130),
                ui.col("POSITION", e -> e.getAssignedPosition().getTitle(), 100),
                ui.col("USERNAME", Employee::getUsername, 115),
                ui.col("STATUS", e -> e.isActive() ? "Active" : "Inactive", 85));

        ObservableList<Employee> src = FXCollections.observableArrayList(ui.manager.getAllEmployees());
        FilteredList<Employee> view = new FilteredList<>(src, e -> true);
        search.textProperty().addListener((o, a, b) -> view.setPredicate(e ->
                b == null
                        || b.isBlank()
                        || ("" + e.getEmployeeId()).contains(b.trim())
                        || e.getName().toLowerCase().contains(b.trim().toLowerCase())));

        table.setItems(view);
        ui.setPage("Employees", "Register employee accounts and manage their information and status", actions, table);
    }

    void registerEmployee() {
        if (!ui.requireManager(true)) return;
        if (ui.manager.getAllDepartments().isEmpty() || ui.manager.getAllJobPositions().isEmpty()) {
            ui.alert(Alert.AlertType.WARNING, "Setup needed", "Add a department and job position first.");
            return;
        }
        TextField id = ui.input("Employee ID"), name = ui.input("Full name"), age = ui.input("Age"), username = ui.input("Username"), password = ui.input("Password");
        ComboBox<Department> dept = ui.departmentBox();
        ComboBox<JobPosition> pos = ui.positionBox();
        CheckBox active = new CheckBox("Account active");
        active.setSelected(true);

        GridPane g = ui.form();
        ui.row(g, 0, "Employee ID", id);
        ui.row(g, 1, "Full name", name);
        ui.row(g, 2, "Age", age);
        ui.row(g, 3, "Department", dept);
        ui.row(g, 4, "Job position", pos);
        ui.row(g, 5, "Username", username);
        ui.row(g, 6, "Password", password);
        ui.row(g, 7, "Status", active);
        if (!ui.confirmForm("Register employee", g)) return;
        try {
            ui.manager.registerEmployee(
                    username.getText(),
                    password.getText(),
                    "Employee",
                    active.isSelected(),
                    Integer.parseInt(id.getText().trim()),
                    name.getText(),
                    dept.getValue(),
                    Integer.parseInt(age.getText().trim()),
                    pos.getValue());
            ui.refresh("Employees");
            ui.success("Employee account created. Provide the employee with their login credentials.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void updateEmployee() {
        if (!ui.requireManager(true)) return;
        Employee e = ui.selected(Employee.class, "Select an employee.");
        if (e == null) return;
        TextField name = ui.input("Full name"), age = ui.input("Age");
        name.setText(e.getName());
        age.setText("" + e.getAge());
        ComboBox<Department> dept = ui.departmentBox();
        dept.setValue(e.getDepartment());
        ComboBox<JobPosition> pos = ui.positionBox();
        pos.setValue(e.getAssignedPosition());

        GridPane g = ui.form();
        ui.row(g, 0, "Employee ID", new Label("" + e.getEmployeeId()));
        ui.row(g, 1, "Username", new Label(e.getUsername()));
        ui.row(g, 2, "Full name", name);
        ui.row(g, 3, "Age", age);
        ui.row(g, 4, "Department", dept);
        ui.row(g, 5, "Job position", pos);
        if (!ui.confirmForm("Update employee", g)) return;
        try {
            e.setName(name.getText());
            e.setAge(Integer.parseInt(age.getText().trim()));
            e.setDepartment(dept.getValue());
            e.promoteTo(pos.getValue());
            ui.manager.updateEmployee(e);
            ui.refresh("Employees");
            ui.success("Employee information updated.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void toggleStatus() {
        if (!ui.requireManager(true)) return;
        Employee e = ui.selected(Employee.class, "Select an employee account.");
        if (e == null) return;
        if (ui.manager.getCurrentUser() != null && e.getEmployeeId() == ui.manager.getCurrentUser().getEmployeeId()) {
            ui.error(new IllegalStateException("You cannot deactivate the account you are signed in with."));
            return;
        }
        e.setActive(!e.isActive());
        ui.runAction("Account status updated.", () -> ui.manager.updateEmployee(e), "Employees");
    }

    void removeEmployee() {
        if (!ui.requireManager(true)) return;
        Employee e = ui.selected(Employee.class, "Select an employee to remove.");
        if (e == null) return;
        if (ui.confirm("Remove employee", "Remove " + e.getName() + "? Existing history will be archived."))
            ui.runAction("Employee removed and archived.", () -> ui.manager.removeEmployee(e.getEmployeeId()), "Employees");
    }

    void showWorkRecords() {
        if (!ui.requireManager(false)) return;
        TableView<WorkRecord> t = ui.workTable(false);
        ui.setPage("Work Records", "Add and review monthly employee work records",
                new HBox(ui.primary("Add work record", e -> addWorkRecord())), t);
    }

    void addWorkRecord() {
        if (!ui.requireManager(true)) return;
        if (ui.manager.getAllEmployees().isEmpty()) {
            ui.alert(Alert.AlertType.WARNING, "No employees", "Register an employee first.");
            return;
        }
        ComboBox<Employee> emp = ui.employeeBox();
        TextField id = ui.input("Four-digit record ID");
        id.setText("" + ui.manager.nextWorkRecordId());
        ComboBox<Integer> month = new ComboBox<>(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        month.setValue(LocalDate.now().getMonthValue());
        TextField year = ui.input("Year"), hours = ui.input("Hours worked");
        year.setText("" + LocalDate.now().getYear());

        GridPane g = ui.form();
        ui.row(g, 0, "Employee", emp);
        ui.row(g, 1, "Record ID", id);
        ui.row(g, 2, "Month", month);
        ui.row(g, 3, "Year", year);
        ui.row(g, 4, "Hours", hours);
        if (!ui.confirmForm("Add work record", g)) return;
        try {
            Employee e = emp.getValue();
            WorkRecord r = new WorkRecord(
                    Integer.parseInt(id.getText().trim()),
                    e.getEmployeeId(),
                    month.getValue(),
                    Integer.parseInt(year.getText().trim()),
                    Double.parseDouble(hours.getText().trim()));
            ui.manager.addWorkRecord(e.getEmployeeId(), r);
            ui.refresh("Work Records");
            ui.success("Work record saved.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }
}
