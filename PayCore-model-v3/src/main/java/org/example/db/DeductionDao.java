package org.example.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes the deductions table. One row is one Deduction, linked
 * to its payroll by payroll_id.
 */
public class DeductionDao {

    /** A single row of the deductions table. */
    public record Row(int id, int payrollId, String type, double amount, String description) {
    }

    private final Connection connection;

    public DeductionDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    public List<Row> findAll() throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, payroll_id, type, amount, description FROM deductions ORDER BY payroll_id, id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                rows.add(new Row(
                        result.getInt("id"),
                        result.getInt("payroll_id"),
                        result.getString("type"),
                        result.getBigDecimal("amount").doubleValue(),
                        result.getString("description")));
            }
        }
        return rows;
    }

    public List<Row> findByPayrollId(int payrollId) throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, payroll_id, type, amount, description FROM deductions "
                + "WHERE payroll_id = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, payrollId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new Row(
                            result.getInt("id"),
                            result.getInt("payroll_id"),
                            result.getString("type"),
                            result.getBigDecimal("amount").doubleValue(),
                            result.getString("description")));
                }
            }
        }
        return rows;
    }

    public int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM deductions")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    public void insert(Row row) throws SQLException {
        String sql = "INSERT INTO deductions (id, payroll_id, type, amount, description) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.id());
            statement.setInt(2, row.payrollId());
            statement.setString(3, row.type());
            statement.setBigDecimal(4, java.math.BigDecimal.valueOf(row.amount()));
            statement.setString(5, row.description());
            statement.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM deductions WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM deductions");
        }
    }
}
