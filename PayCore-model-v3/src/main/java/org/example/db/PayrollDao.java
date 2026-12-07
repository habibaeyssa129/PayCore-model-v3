package org.example.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes the payrolls table. One row is one Payroll.
 *
 * The amounts are the values that were calculated when the payroll was
 * processed. They are stored and read back as they are; a reload never
 * recalculates them.
 */
public class PayrollDao {

    /** A single row of the payrolls table. */
    public record Row(int id, int employeeId, int workRecordId, int positionId, int month, int year,
                      double gross, double tax, double totalDeductions, double net, double bonus) {
    }

    private final Connection connection;

    public PayrollDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    public List<Row> findAll() throws SQLException {
        List<Row> rows = new ArrayList<>();
        String sql = "SELECT id, employee_id, work_record_id, position_id, month, year, gross, tax, "
                + "total_deductions, net, bonus FROM payrolls ORDER BY id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                rows.add(new Row(
                        result.getInt("id"),
                        result.getInt("employee_id"),
                        result.getInt("work_record_id"),
                        result.getInt("position_id"),
                        result.getInt("month"),
                        result.getInt("year"),
                        result.getBigDecimal("gross").doubleValue(),
                        result.getBigDecimal("tax").doubleValue(),
                        result.getBigDecimal("total_deductions").doubleValue(),
                        result.getBigDecimal("net").doubleValue(),
                        result.getBigDecimal("bonus").doubleValue()));
            }
        }
        return rows;
    }

    public int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM payrolls")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    public void insert(Row row) throws SQLException {
        String sql = "INSERT INTO payrolls "
                + "(id, employee_id, work_record_id, position_id, month, year, gross, tax, total_deductions, net, bonus) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.id());
            statement.setInt(2, row.employeeId());
            statement.setInt(3, row.workRecordId());
            statement.setInt(4, row.positionId());
            statement.setInt(5, row.month());
            statement.setInt(6, row.year());
            statement.setBigDecimal(7, java.math.BigDecimal.valueOf(row.gross()));
            statement.setBigDecimal(8, java.math.BigDecimal.valueOf(row.tax()));
            statement.setBigDecimal(9, java.math.BigDecimal.valueOf(row.totalDeductions()));
            statement.setBigDecimal(10, java.math.BigDecimal.valueOf(row.net()));
            statement.setBigDecimal(11, java.math.BigDecimal.valueOf(row.bonus()));
            statement.executeUpdate();
        }
    }

    public void update(Row row) throws SQLException {
        String sql = "UPDATE payrolls SET employee_id = ?, work_record_id = ?, position_id = ?, month = ?, "
                + "year = ?, gross = ?, tax = ?, total_deductions = ?, net = ?, bonus = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, row.employeeId());
            statement.setInt(2, row.workRecordId());
            statement.setInt(3, row.positionId());
            statement.setInt(4, row.month());
            statement.setInt(5, row.year());
            statement.setBigDecimal(6, java.math.BigDecimal.valueOf(row.gross()));
            statement.setBigDecimal(7, java.math.BigDecimal.valueOf(row.tax()));
            statement.setBigDecimal(8, java.math.BigDecimal.valueOf(row.totalDeductions()));
            statement.setBigDecimal(9, java.math.BigDecimal.valueOf(row.net()));
            statement.setBigDecimal(10, java.math.BigDecimal.valueOf(row.bonus()));
            statement.setInt(11, row.id());
            statement.executeUpdate();
        }
    }

    public void deleteById(int id) throws SQLException {
        String sql = "DELETE FROM payrolls WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM payrolls");
        }
    }
}
