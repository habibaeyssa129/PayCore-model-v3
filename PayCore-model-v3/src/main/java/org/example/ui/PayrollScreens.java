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

final class PayrollScreens {
    private final UiBase ui;

    PayrollScreens(UiBase ui) {
        this.ui = ui;
    }

    void showPayroll() {
        if (!ui.requireManager(false)) return;
        if (ui.manager.getAllEmployees().isEmpty()) {
            ui.setPage("Payroll", "Process payroll and review history", new Label("Register an employee first."));
            return;
        }
        ComboBox<Employee> emp = ui.employeeBox();
        TextField year = ui.input("Year");
        year.setText("" + LocalDate.now().getYear());
        ComboBox<Integer> month = new ComboBox<>(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        month.setValue(LocalDate.now().getMonthValue());

        CheckBox include = new CheckBox("Include a deduction");
        TextField type = ui.input("Deduction type"), amount = ui.input("Amount"), desc = ui.input("Description");
        HBox period = new HBox(10, ui.field("Employee", emp), ui.field("Month", month), ui.field("Year", year));
        HBox deductions = new HBox(10, ui.field("Type", type), ui.field("Amount", amount), ui.field("Description", desc));
        deductions.visibleProperty().bind(include.selectedProperty());
        deductions.managedProperty().bind(include.selectedProperty());

        Button plain = ui.primary("Process without deductions", e -> processPayroll(emp, month, year, null, null, null));
        Button with = ui.secondary("Process with deduction", e -> processPayroll(emp, month, year, type, amount, desc));
        VBox panel = new VBox(12, new Label("Process payroll"), period, include, deductions, new HBox(9, plain, with));
        panel.getStyleClass().add("content-card");
        panel.setPadding(new javafx.geometry.Insets(18));

        TableView<Payroll> t = ui.payrollTable(false);
        Runnable load = () -> {
            Employee e = emp.getValue();
            t.setItems(FXCollections.observableArrayList(e == null ? ui.manager.getAllPayrolls() : e.getPayrollHistory()));
        };
        emp.valueProperty().addListener((o, a, b) -> load.run());
        load.run();

        ui.setPage("Payroll", "Use PayrollManager to calculate and save employee payrolls", panel,
                new HBox(ui.secondary("View selected payslip", e -> viewPayslip(t.getSelectionModel().getSelectedItem()))), t);
    }

    void processPayroll(ComboBox<Employee> emp, ComboBox<Integer> month, TextField year, TextField type, TextField amount, TextField desc) {
        if (!ui.requireManager(true)) return;
        try {
            Employee e = emp.getValue();
            if (e == null) throw new IllegalArgumentException("Select an employee.");
            int y = Integer.parseInt(year.getText().trim());
            Payroll p;
            if (type == null) p = ui.manager.processPayroll(e.getEmployeeId(), month.getValue(), y);
            else {
                int id = 1;
                for (Payroll old : ui.manager.getAllPayrolls())
                    for (Deduction d : old.getDeductions())
                        id = Math.max(id, d.getDeductionId() + 1);
                Deduction d = new Deduction(id, type.getText(), Double.parseDouble(amount.getText().trim()), desc.getText());
                p = ui.manager.processPayroll(e.getEmployeeId(), month.getValue(), y, List.of(d));
            }
            ui.refresh("Payroll");
            ui.success("Payroll processed and saved.");
            showPayslip(p);
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void showArchive() {
        if (!ui.requireManager(false)) return;
        List<ArchivedEmployee> archived = ui.manager.getArchivedEmployees();

        TableView<ArchivedEmployee> table = ui.table("No employee has been removed yet.");
        table.getColumns().addAll(
                ui.col("EMPLOYEE ID", a -> "" + a.employeeId(), 95),
                ui.col("NAME", ArchivedEmployee::name, 160),
                ui.col("USERNAME", ArchivedEmployee::username, 115),
                ui.col("ROLE", ArchivedEmployee::role, 85),
                ui.col("DEPARTMENT", a -> a.departmentName() == null ? "-" : a.departmentName(), 115),
                ui.col("POSITION", a -> a.positionName() == null ? "-" : a.positionName(), 100),
                ui.col("ARCHIVED AT", a -> a.archivedAt() == null ? "-"
                        : a.archivedAt().toLocalDate() + " " + String.format("%02d:%02d", a.archivedAt().getHour(), a.archivedAt().getMinute()), 150));
        table.setItems(FXCollections.observableArrayList(archived));
        table.setPrefHeight(190);

        TableView<ArchivedEmployee.ArchivedWorkRecord> records = ui.table("Select an archived employee above.");
        records.getColumns().addAll(
                ui.col("RECORD ID", r -> "" + r.recordId(), 100),
                ui.col("MONTH", r -> "" + r.month(), 75),
                ui.col("YEAR", r -> "" + r.year(), 75),
                ui.col("HOURS", r -> "" + r.hoursWorked(), 95));
        records.setPrefHeight(130);

        TableView<ArchivedEmployee.ArchivedPayroll> payrolls = ui.table("Select an archived employee above.");
        payrolls.getColumns().addAll(
                ui.col("PAYROLL ID", p -> "" + p.payrollId(), 95),
                ui.col("MONTH", p -> "" + p.month(), 70),
                ui.col("YEAR", p -> "" + p.year(), 70),
                ui.col("GROSS", p -> ui.money(p.gross()), 110),
                ui.col("TAX", p -> ui.money(p.tax()), 100),
                ui.col("DEDUCTIONS", p -> ui.money(p.totalDeductions()), 110),
                ui.col("NET SALARY", p -> ui.money(p.net()), 110));
        payrolls.setPrefHeight(130);

        table.getSelectionModel().selectedItemProperty().addListener((o, old, selected) -> {
            records.setItems(FXCollections.observableArrayList(selected == null ? List.of() : selected.workRecords()));
            payrolls.setItems(FXCollections.observableArrayList(selected == null ? List.of() : selected.payrolls()));
        });
        if (!archived.isEmpty()) table.getSelectionModel().selectFirst();

        ui.setPage("Archive", "Employees who were removed, with the records kept for them. Read only.",
                ui.cardBox("Archived employees", table),
                ui.cardBox("Archived work records", records),
                ui.cardBox("Archived payrolls", payrolls));
    }

    void showMyPayslips() {
        Employee e = ui.manager.getCurrentUser();
        if (!MainApp.isEmployee(e)) {
            ui.navigate("My Info");
            return;
        }
        TableView<Payroll> t = ui.payrollTable(true);
        t.setItems(FXCollections.observableArrayList(e.getPayrollHistory()));
        ui.setPage("My Payslips", "Your payroll history",
                new HBox(ui.secondary("View payslip details", a -> viewPayslip(t.getSelectionModel().getSelectedItem()))), t);
    }

    void viewPayslip(Payroll p) {
        if (p == null) {
            ui.alert(Alert.AlertType.INFORMATION, "Payslip", "Select a payslip first.");
            return;
        }
        showPayslip(p);
    }

    void showPayslip(Payroll p) {
        TextArea area = new TextArea(p.generatePayslip() + "\nBonus: " + ui.money(p.getBonusAmount()));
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
}
