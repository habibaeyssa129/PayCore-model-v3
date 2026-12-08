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

/** Shared helpers every screen uses: page layout, form fields, tables, dialogs. */
abstract class UiBase {
    protected MainApp app;
    protected PayrollManager manager;
    protected Employee currentUser;
    protected Label pageTitleLabel;
    protected StackPane pageHost;

    /** The shell implements this so a screen can ask to move to another route. */
    abstract void navigate(String route);


    protected void setPage(String title, String description, Node... nodes) {
        pageTitleLabel.setText(title);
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
        pageHost.getChildren().setAll(scroll);
    }

    protected VBox stat(String title, String value, String note) {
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

    protected boolean managerOnly(String route) {
        return List.of("Dashboard", "Departments", "Job Positions", "Employees", "Work Records", "Payroll", "Financial Reports", "Tax Summary", "Archive").contains(route);
    }

    protected boolean requireManager(boolean showMessage) {
        if (MainApp.isManager(manager == null ? null : manager.getCurrentUser())) return true;
        if (showMessage) alert(Alert.AlertType.ERROR, "Access denied", "Manager access is required for this action.");
        return false;
    }

    protected ComboBox<Department> departmentBox() {
        ComboBox<Department> b = new ComboBox<>(FXCollections.observableArrayList(manager.getAllDepartments()));
        b.setPromptText("Select department");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    protected ComboBox<JobPosition> positionBox() {
        ComboBox<JobPosition> b = new ComboBox<>(FXCollections.observableArrayList(manager.getAllJobPositions()));
        b.setPromptText("Select job position");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setConverter(new StringConverter<>() {
            public String toString(JobPosition p) { return p == null ? "" : p.getTitle() + " (#" + p.getPositionId() + ")"; }
            public JobPosition fromString(String s) { return null; }
        });
        return b;
    }
    protected ComboBox<Employee> employeeBox() {
        ComboBox<Employee> b = new ComboBox<>(FXCollections.observableArrayList(manager.getAllEmployees()));
        b.setPromptText("Select employee");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setConverter(new StringConverter<>() {
            public String toString(Employee e) { return e == null ? "" : e.getName() + " (#" + e.getEmployeeId() + ")"; }
            public Employee fromString(String s) { return null; }
        });
        return b;
    }

    protected TableView<WorkRecord> workTable(boolean own) {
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

    protected TableView<Payroll> payrollTable(boolean employee) {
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

    protected TextField input(String prompt) {
        TextField t = new TextField();
        t.setPromptText(prompt);
        t.setMaxWidth(Double.MAX_VALUE);
        return t;
    }

    protected Node field(String label, Node control) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        VBox box = new VBox(5, l, control);
        box.setMinWidth(125);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    protected GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(12);
        g.setPadding(new javafx.geometry.Insets(8));
        return g;
    }

    protected void row(GridPane g, int i, String label, Node control) {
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

    protected boolean confirmForm(String title, Node content) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(title);
        d.setHeaderText(title);
        d.getDialogPane().setContent(content);
        d.getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL, ButtonType.OK);
        d.getDialogPane().setMinWidth(430);
        if (pageHost.getScene() != null) d.initOwner(pageHost.getScene().getWindow());
        Optional<ButtonType> r = d.showAndWait();
        return r.isPresent() && r.get() == ButtonType.OK;
    }
    protected boolean confirm(String title, String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.CANCEL, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(title);
        return a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    protected void alert(Alert.AlertType type, String title, String message) {
        Alert a = new Alert(type, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(title);
        if (pageHost.getScene() != null) a.initOwner(pageHost.getScene().getWindow());
        a.showAndWait();
    }

    protected void error(Exception ex) {
        alert(Alert.AlertType.ERROR, "Could not complete action", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
    }

    protected void success(String message) {
        alert(Alert.AlertType.INFORMATION, "Success", message);
    }

    protected void runAction(String message, Runnable action, String page) {
        try {
            action.run();
            navigate(page);
            success(message);
        } catch (Exception ex) {
            error(ex);
        }
    }

    protected void refresh(String page) {
        navigate(page);
    }

    protected Button primary(String text, javafx.event.EventHandler<javafx.event.ActionEvent> h) {
        Button b = new Button(text);
        b.getStyleClass().add("primary-button");
        b.setOnAction(h);
        return b;
    }

    protected Button secondary(String text, javafx.event.EventHandler<javafx.event.ActionEvent> h) {
        Button b = new Button(text);
        b.getStyleClass().add("secondary-button");
        b.setOnAction(h);
        return b;
    }

    protected Button danger(String text, javafx.event.EventHandler<javafx.event.ActionEvent> h) {
        Button b = new Button(text);
        b.getStyleClass().add("danger-button");
        b.setOnAction(h);
        return b;
    }

    protected <T> TableView<T> table(String empty) {
        TableView<T> t = new TableView<>();
        Label p = new Label(empty);
        p.getStyleClass().add("muted-text");
        t.setPlaceholder(p);
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setPrefHeight(430);
        return t;
    }

    protected <T> TableColumn<T, String> col(String name, Function<T, String> value, double width) {
        TableColumn<T, String> c = new TableColumn<>(name);
        c.setCellValueFactory(d -> new SimpleStringProperty(value.apply(d.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    protected VBox cardBox(String title, Node body) {
        Label h = new Label(title);
        h.getStyleClass().add("section-title");
        VBox box = new VBox(12, h, body);
        box.getStyleClass().add("content-card");
        box.setPadding(new javafx.geometry.Insets(20));
        return box;
    }

    protected HBox reportLine(String label, String value) {
        Label l = new Label(label);
        l.getStyleClass().add("muted-text");
        Label v = new Label(value);
        v.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return new HBox(10, l, spacer, v);
    }

    protected <T> T selected(Class<T> type, String message) {
        Node n = pageHost.lookup(".table-view");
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

    protected String money(double value) {
        return String.format("EGP %,.2f", value);
    }
}
