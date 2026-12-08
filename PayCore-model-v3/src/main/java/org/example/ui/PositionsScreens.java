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

final class PositionsScreens {
    private final UiBase ui;

    PositionsScreens(UiBase ui) {
        this.ui = ui;
    }

    void showPositions() {
        if (!ui.requireManager(false)) return;
        HBox actions = new HBox(9,
                ui.primary("Add position", e -> addPosition()),
                ui.secondary("Update pay rates", e -> editPosition()),
                ui.secondary("View details", e -> positionDetails()),
                ui.danger("Remove", e -> removePosition()));

        TableView<JobPosition> table = ui.table("No job positions found.");
        table.getColumns().addAll(
                ui.col("ID", p -> "" + p.getPositionId(), 75),
                ui.col("JOB TITLE", JobPosition::getTitle, 130),
                ui.col("BASE SALARY", p -> ui.money(p.getBaseSalary()), 130),
                ui.col("HOURLY RATE", p -> ui.money(p.getHourlyRate()), 125),
                ui.col("ALLOWANCES", p -> ui.money(p.getAllowances()), 125));
        table.setItems(FXCollections.observableArrayList(ui.manager.getAllJobPositions()));

        Label note = new Label("Base salary is fixed at EGP 5,000 in JobPosition.");
        note.getStyleClass().add("muted-text");

        ui.setPage("Job Positions", "Add job positions and manage their hourly rates", actions, table, note);
    }

    void addPosition() {
        if (!ui.requireManager(true)) return;
        TextField id = ui.input("Position ID"), title = ui.input("Job title"), hour = ui.input("Hourly rate"), allow = ui.input("Allowances");
        GridPane g = ui.form();
        ui.row(g, 0, "Position ID", id);
        ui.row(g, 1, "Job title", title);
        ui.row(g, 2, "Base salary", new Label("EGP 5,000 (fixed)"));
        ui.row(g, 3, "Hourly rate", hour);
        ui.row(g, 4, "Allowances", allow);
        if (!ui.confirmForm("Add job position", g)) return;
        try {
            ui.manager.createJobPosition(
                    Integer.parseInt(id.getText().trim()),
                    title.getText(),
                    Double.parseDouble(hour.getText().trim()),
                    Double.parseDouble(allow.getText().trim()));
            ui.refresh("Job Positions");
            ui.success("Job position added.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void editPosition() {
        if (!ui.requireManager(true)) return;
        JobPosition p = ui.selected(JobPosition.class, "Select a job position.");
        if (p == null) return;
        TextField hour = ui.input("Hourly rate"), allow = ui.input("Allowances");
        hour.setText("" + p.getHourlyRate());
        allow.setText("" + p.getAllowances());
        GridPane g = ui.form();
        ui.row(g, 0, "Position", new Label(p.getTitle() + " (#" + p.getPositionId() + ")"));
        ui.row(g, 1, "Base salary", new Label(ui.money(p.getBaseSalary()) + " (fixed)"));
        ui.row(g, 2, "Hourly rate", hour);
        ui.row(g, 3, "Allowances", allow);
        if (!ui.confirmForm("Update position", g)) return;
        try {
            ui.manager.updateJobPosition(
                    p.getPositionId(),
                    Double.parseDouble(hour.getText().trim()),
                    Double.parseDouble(allow.getText().trim()));
            ui.refresh("Job Positions");
            ui.success("Pay rates updated.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void positionDetails() {
        JobPosition p = ui.selected(JobPosition.class, "Select a job position.");
        if (p != null)
            ui.alert(Alert.AlertType.INFORMATION, "Position details",
                    "ID: " + p.getPositionId()
                            + "\nTitle: " + p.getTitle()
                            + "\nBase salary: " + ui.money(p.getBaseSalary()) + " (fixed)\nHourly rate: " + ui.money(p.getHourlyRate())
                            + "\nAllowances: " + ui.money(p.getAllowances()));
    }

    void removePosition() {
        if (!ui.requireManager(true)) return;
        JobPosition p = ui.selected(JobPosition.class, "Select a position to remove.");
        if (p != null && ui.confirm("Remove job position", "Remove position #" + p.getPositionId() + "?"))
            ui.runAction("Position removed.", () -> ui.manager.removeJobPosition(p.getPositionId()), "Job Positions");
    }
}
