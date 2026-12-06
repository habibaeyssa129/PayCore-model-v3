package org.example.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes the employees table. One row is one Employee.
 *
 * The password is stored as the SHA-256 hash the User class produces;
 * the plain password is never written to the database.
 */
public class EmployeeDao {

    /** A single row of the employees table. */
    public record Row(int id, String username, String passwordHash, String role, boolean active,
                      String name, int age, int departmentId, int positionId) {
    }

    private final Connection connection;

    public EmployeeDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    public List<Row> findAll() throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, username, password_hash, role, is_active, name, age, department_id, position_id "
                + "FROM employees ORDER BY id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                rows.add(new Row(
                        result.getInt("id"),
                        result.getString("username"),
                        result.getString("password_hash"),
                        result.getString("role"),
                        result.getBoolean("is_active"),
                        result.getString("name"),
                        result.getInt("age"),
                        result.getInt("department_id"),
                        result.getInt("position_id")));
            }
        }
        return rows;
    }

    public Row findById(int id) throws SQLException {
        String sql = "SELECT id, username, password_hash, role, is_active, name, age, department_id, position_id "
                + "FROM employees WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new Row(
                        result.getInt("id"),
                        result.getString("username"),
                        result.getString("password_hash"),
                        result.getString("role"),
                        result.getBoolean("is_active"),
                        result.getString("name"),
                        result.getInt("age"),
                        result.getInt("department_id"),
                        result.getInt("position_id"));
            }
        }
    }

    public int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM employees")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    public void insert(Row row) throws SQLException {
        String sql = "INSERT INTO employees "
                + "(id, username, password_hash, role, is_active, name, age, department_id, position_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.id());
            statement.setString(2, row.username());
            statement.setString(3, row.passwordHash());
            statement.setString(4, row.role());
            statement.setBoolean(5, row.active());
            statement.setString(6, row.name());
            statement.setInt(7, row.age());
            statement.setInt(8, row.departmentId());
            statement.setInt(9, row.positionId());
            statement.executeUpdate();
        }
    }

    public void update(Row row) throws SQLException {
        String sql = "UPDATE employees SET username = ?, password_hash = ?, role = ?, is_active = ?, "
                + "name = ?, age = ?, department_id = ?, position_id = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, row.username());
            statement.setString(2, row.passwordHash());
            statement.setString(3, row.role());
            statement.setBoolean(4, row.active());
            statement.setString(5, row.name());
            statement.setInt(6, row.age());
            statement.setInt(7, row.departmentId());
            statement.setInt(8, row.positionId());
            statement.setInt(9, row.id());
            statement.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM employees WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM employees");
        }
    }
}
