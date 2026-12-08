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

final class ReportScreens {
    private final UiBase ui;

    ReportScreens(UiBase ui) {
        this.ui = ui;
    }

    void showFinancialReports() {
        if (!ui.requireManager(false)) return;
        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("Monthly", "Annual"));
        type.setValue("Monthly");
        ComboBox<Integer> month = new ComboBox<>(FXCollections.observableArrayList(java.util.stream.IntStream.rangeClosed(1, 12).boxed().toList()));
        month.setValue(LocalDate.now().getMonthValue());
        TextField year = ui.input("Year");
        year.setText("" + LocalDate.now().getYear());
        month.disableProperty().bind(type.valueProperty().isEqualTo("Annual"));

        VBox result = new VBox(10);
        result.getStyleClass().add("content-card");
        result.setPadding(new javafx.geometry.Insets(20));

        Button generate = ui.primary("Generate report", e -> {
            try {
                if (!ui.requireManager(true)) return;
                int y = Integer.parseInt(year.getText().trim());
                FinancialReport r = type.getValue().equals("Monthly")
                        ? ui.manager.generateMonthlyReport(month.getValue(), y)
                        : ui.manager.generateAnnualReport(y);
                ReportGenerator report = r;
                TextArea text = new TextArea(report.generateReport());
                text.setEditable(false);
                text.setWrapText(true);
                text.setPrefRowCount(7);

                result.getChildren().setAll(
                        ui.reportLine("Report ID", "" + r.getReportId()),
                        ui.reportLine("Report type", r.getReportType()),
                        ui.reportLine("Month", r.getReportType().equalsIgnoreCase("Monthly") ? "" + r.getMonth() : "—"),
                        ui.reportLine("Year", "" + r.getYear()),
                        ui.reportLine("Total gross salaries", ui.money(r.getTotalGrossSalaries())),
                        ui.reportLine("Total taxes", ui.money(r.getTotalTaxes())),
                        ui.reportLine("Total deductions", ui.money(r.getTotalDeductions())),
                        ui.reportLine("Total net salaries", ui.money(r.getTotalNetSalaries())),
                        text);
            } catch (Exception ex) {
                ui.error(ex);
            }
        });

        ui.setPage("Financial Reports", "Generate monthly or annual totals from saved payrolls",
                new HBox(10, ui.field("Report type", type), ui.field("Month", month), ui.field("Year", year), generate), result);
    }

    void showTaxSummary() {
        if (!ui.requireManager(false)) return;
        if (ui.manager.getAllEmployees().isEmpty()) {
            ui.setPage("Tax Summary", "Generate an employee tax summary by year", new Label("No employees are available."));
            return;
        }
        ComboBox<Employee> emp = ui.employeeBox();
        TextField year = ui.input("Year");
        year.setText("" + LocalDate.now().getYear());
        VBox result = new VBox(10);
        result.getStyleClass().add("content-card");
        result.setPadding(new javafx.geometry.Insets(20));

        Button generate = ui.primary("Generate tax summary", e -> {
            try {
                if (!ui.requireManager(true)) return;
                if (emp.getValue() == null) throw new IllegalArgumentException("Select an employee.");
                TaxSummary s = ui.manager.generateTaxSummary(emp.getValue().getEmployeeId(), Integer.parseInt(year.getText().trim()));
                ReportGenerator report = s;
                TextArea text = new TextArea(report.generateReport());
                text.setEditable(false);
                text.setWrapText(true);
                text.setPrefRowCount(6);

                result.getChildren().setAll(
                        ui.reportLine("Employee name", s.getEmployee().getName()),
                        ui.reportLine("Year", "" + s.getYear()),
                        ui.reportLine("Total gross income", ui.money(s.getTotalGrossIncome())),
                        ui.reportLine("Total tax paid", ui.money(s.getTotalTaxPaid())),
                        text);
            } catch (Exception ex) {
                ui.error(ex);
            }
        });

        ui.setPage("Tax Summary", "Select an employee and year",
                new HBox(10, ui.field("Employee", emp), ui.field("Year", year), generate), result);
    }
}
