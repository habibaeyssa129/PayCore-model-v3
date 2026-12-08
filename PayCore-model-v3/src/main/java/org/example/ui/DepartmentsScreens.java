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

final class DepartmentsScreens {
    private final UiBase ui;

    DepartmentsScreens(UiBase ui) {
        this.ui = ui;
    }

    void showDepartments() {
        if (!ui.requireManager(false)) return;
        TextField search = ui.input("Search departments by name or ID");
        search.setMaxWidth(300);
        HBox actions = new HBox(9, search,
                ui.primary("Add department", e -> addDepartment()),
                ui.secondary("Update name", e -> editDepartment()),
                ui.danger("Remove", e -> removeDepartment()));

        TableView<Department> table = ui.table("No departments found.");
        table.getColumns().addAll(
                ui.col("ID", d -> "" + d.getDeptId(), 90),
                ui.col("DEPARTMENT NAME", Department::getDeptName, 250),
                ui.col("EMPLOYEES", d -> "" + ui.manager.countEmployeesInDepartment(d.getDeptId()), 110));

        ObservableList<Department> src = FXCollections.observableArrayList(ui.manager.getAllDepartments());
        FilteredList<Department> view = new FilteredList<>(src, d -> true);
        search.textProperty().addListener((o, a, b) -> view.setPredicate(d ->
                b == null
                        || b.isBlank()
                        || d.getDeptName().toLowerCase().contains(b.trim().toLowerCase())
                        || ("" + d.getDeptId()).contains(b.trim())));

        table.setItems(view);
        ui.setPage("Departments", "Add, search, rename, and manage departments", actions, table);
    }

    void addDepartment() {
        if (!ui.requireManager(true)) return;
        TextField id = ui.input("Department ID"), name = ui.input("Department name");
        GridPane g = ui.form();
        ui.row(g, 0, "Department ID", id);
        ui.row(g, 1, "Name", name);
        if (!ui.confirmForm("Add department", g)) return;
        try {
            ui.manager.createDepartment(Integer.parseInt(id.getText().trim()), name.getText());
            ui.refresh("Departments");
            ui.success("Department added.");
        } catch (Exception ex) {
            ui.error(ex);
        }
    }

    void editDepartment() {
        if (!ui.requireManager(true)) return;
        Department d = ui.selected(Department.class, "Select a department to update.");
        if (d == null) return;
        TextInputDialog dlg = new TextInputDialog(d.getDeptName());
        dlg.setTitle("Update department");
        dlg.setHeaderText("Rename department " + d.getDeptId());
        dlg.setContentText("Department name:");
        dlg.showAndWait().ifPresent(name ->
                ui.runAction("Department updated.", () -> ui.manager.updateDepartment(d.getDeptId(), name), "Departments"));
    }

    void removeDepartment() {
        if (!ui.requireManager(true)) return;
        Department d = ui.selected(Department.class, "Select a department to remove.");
        if (d == null) return;
        if (ui.confirm("Remove department", "Remove '" + d.getDeptName() + "'?"))
            ui.runAction("Department removed.", () -> ui.manager.removeDepartment(d.getDeptId()), "Departments");
    }
}
