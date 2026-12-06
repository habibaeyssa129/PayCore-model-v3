package org.example.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the positions table. One row is one JobPosition. */
public class PositionDao {

    /** A single row of the positions table. */
    public record Row(int id, String title, double hourlyRate, double allowances) {
    }

    private final Connection connection;

    public PositionDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    public List<Row> findAll() throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, title, hourly_rate, allowances FROM positions ORDER BY id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                rows.add(new Row(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getBigDecimal("hourly_rate").doubleValue(),
                        result.getBigDecimal("allowances").doubleValue()));
            }
        }
        return rows;
    }

    public int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM positions")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    public void insert(Row row) throws SQLException {
        String sql = "INSERT INTO positions (id, title, hourly_rate, allowances) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.id());
            statement.setString(2, row.title());
            statement.setBigDecimal(3, java.math.BigDecimal.valueOf(row.hourlyRate()));
            statement.setBigDecimal(4, java.math.BigDecimal.valueOf(row.allowances()));
            statement.executeUpdate();
        }
    }

    public void update(Row row) throws SQLException {
        String sql = "UPDATE positions SET title = ?, hourly_rate = ?, allowances = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, row.title());
            statement.setBigDecimal(2, java.math.BigDecimal.valueOf(row.hourlyRate()));
            statement.setBigDecimal(3, java.math.BigDecimal.valueOf(row.allowances()));
            statement.setInt(4, row.id());
            statement.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM positions WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM positions");
        }
    }
}
