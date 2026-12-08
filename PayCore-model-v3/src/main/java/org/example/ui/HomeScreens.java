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

final class HomeScreens {
    private final UiBase ui;

    HomeScreens(UiBase ui) {
        this.ui = ui;
    }

    void showManagerHome() {
        if (!ui.requireManager(false)) return;
        LocalDate now = LocalDate.now();
        HBox cards = new HBox(14,
                ui.stat("Employees", String.valueOf(ui.manager.getAllEmployees().size()), "Registered accounts"),
                ui.stat("Departments", String.valueOf(ui.manager.getDepartmentCount()), "Managed departments"),
                ui.stat("Work records", String.valueOf(ui.manager.getAllWorkRecords().size()), "Saved periods"),
                ui.stat("Payrolls this month", String.valueOf(ui.manager.getPayrollCount(now.getMonthValue(), now.getYear())), "Current period"));

        TableView<Payroll> table = ui.table("No payroll has been processed yet.");
        table.getColumns().addAll(
                ui.col("PAYROLL ID", p -> "" + p.getPayrollId(), 90),
                ui.col("EMPLOYEE", Payroll::getEmployeeName, 180),
                ui.col("PERIOD", p -> p.getMonth() + "/" + p.getYear(), 90),
                ui.col("GROSS", p -> ui.money(p.getGrossSalary()), 120),
                ui.col("TAX", p -> ui.money(p.getTaxAmount()), 110),
                ui.col("NET", p -> ui.money(p.getNetSalary()), 120));

        List<Payroll> recent = new ArrayList<>(ui.manager.getAllPayrolls());
        recent.sort(Comparator.comparingInt(Payroll::getYear).thenComparingInt(Payroll::getMonth).reversed());
        table.setItems(FXCollections.observableArrayList(recent.subList(0, Math.min(8, recent.size()))));
        table.setPrefHeight(285);

        VBox activity = ui.cardBox("Recent payroll activity", table);
        ui.setPage("Dashboard", "Overview of your payroll operations", cards, activity);
    }
}
