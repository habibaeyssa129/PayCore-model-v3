package org.example.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the work_records table. One row is one WorkRecord. */
public class WorkRecordDao {

    /** A single row of the work_records table. */
    public record Row(int id, int employeeId, int month, int year, double hoursWorked) {
    }

    private final Connection connection;

    public WorkRecordDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    public List<Row> findAll() throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, employee_id, month, year, hours_worked FROM work_records ORDER BY id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                rows.add(new Row(
                        result.getInt("id"),
                        result.getInt("employee_id"),
                        result.getInt("month"),
                        result.getInt("year"),
                        result.getBigDecimal("hours_worked").doubleValue()));
            }
        }
        return rows;
    }

    public int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM work_records")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    public void insert(Row row) throws SQLException {
        String sql = "INSERT INTO work_records (id, employee_id, month, year, hours_worked) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.id());
            statement.setInt(2, row.employeeId());
            statement.setInt(3, row.month());
            statement.setInt(4, row.year());
            statement.setBigDecimal(5, java.math.BigDecimal.valueOf(row.hoursWorked()));
            statement.executeUpdate();
        }
    }

    public void update(Row row) throws SQLException {
        String sql = "UPDATE work_records SET employee_id = ?, month = ?, year = ?, hours_worked = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.employeeId());
            statement.setInt(2, row.month());
            statement.setInt(3, row.year());
            statement.setBigDecimal(4, java.math.BigDecimal.valueOf(row.hoursWorked()));
            statement.setInt(5, row.id());
            statement.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM work_records WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM work_records");
        }
    }
}
