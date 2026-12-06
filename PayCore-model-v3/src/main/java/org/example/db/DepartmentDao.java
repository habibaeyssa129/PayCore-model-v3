package org.example.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the departments table. One row is one Department. */
public class DepartmentDao {

    /** A single row of the departments table. */
    public record Row(int id, String name) {
    }

    private final Connection connection;

    public DepartmentDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    public List<Row> findAll() throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, name FROM departments ORDER BY id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                rows.add(new Row(result.getInt("id"), result.getString("name")));
            }
        }
        return rows;
    }

    public int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM departments")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    public void insert(Row row) throws SQLException {
        String sql = "INSERT INTO departments (id, name) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.id());
            statement.setString(2, row.name());
            statement.executeUpdate();
        }
    }

    public void update(Row row) throws SQLException {
        String sql = "UPDATE departments SET name = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, row.name());
            statement.setInt(2, row.id());
            statement.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM departments WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM departments");
        }
    }
}
