package org.example.db;

import org.example.ArchivedEmployee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes a removed employee and their history into the archive tables.
 *
 * The old data/archive_employees.txt line did the same thing: when a
 * manager removes an employee, the employee and their work records and
 * payrolls are copied here before the live rows are deleted.
 */
public class ArchiveDao {

    /** Everything that is kept about one removed employee. */
    public record EmployeeSnapshot(int employeeId, String username, String name, String role, int age,
                                   String departmentName, String positionName,
                                   List<WorkRecordDao.Row> workRecords,
                                   List<PayrollDao.Row> payrolls) {
    }

    private final Connection connection;

    public ArchiveDao(Connection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }
        this.connection = connection;
    }

    /** Copies one removed employee into the archive. Returns the archive id. */
    public long insert(EmployeeSnapshot snapshot) throws SQLException {
        long archiveId;
        String employeeSql = "INSERT INTO archived_employees "
                + "(employee_id, username, name, role, age, department_name, position_name) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";
        try (PreparedStatement statement = connection.prepareStatement(employeeSql)) {
            statement.setInt(1, snapshot.employeeId());
            statement.setString(2, snapshot.username());
            statement.setString(3, snapshot.name());
            statement.setString(4, snapshot.role());
            statement.setInt(5, snapshot.age());
            statement.setString(6, snapshot.departmentName());
            statement.setString(7, snapshot.positionName());
            try (ResultSet keys = statement.executeQuery()) {
                if (!keys.next()) {
                    throw new SQLException("The archive insert did not return an id");
                }
                archiveId = keys.getLong(1);
            }
        }

        String recordSql = "INSERT INTO archived_work_records "
                + "(archive_id, record_id, month, year, hours_worked) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(recordSql)) {
            for (WorkRecordDao.Row row : snapshot.workRecords()) {
                statement.setLong(1, archiveId);
                statement.setInt(2, row.id());
                statement.setInt(3, row.month());
                statement.setInt(4, row.year());
                statement.setBigDecimal(5, java.math.BigDecimal.valueOf(row.hoursWorked()));
                statement.addBatch();
            }
            statement.executeBatch();
        }

        String payrollSql = "INSERT INTO archived_payrolls "
                + "(archive_id, payroll_id, month, year, gross, tax, total_deductions, net) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(payrollSql)) {
            for (PayrollDao.Row row : snapshot.payrolls()) {
                statement.setLong(1, archiveId);
                statement.setInt(2, row.id());
                statement.setInt(3, row.month());
                statement.setInt(4, row.year());
                statement.setBigDecimal(5, java.math.BigDecimal.valueOf(row.gross()));
                statement.setBigDecimal(6, java.math.BigDecimal.valueOf(row.tax()));
                statement.setBigDecimal(7, java.math.BigDecimal.valueOf(row.totalDeductions()));
                statement.setBigDecimal(8, java.math.BigDecimal.valueOf(row.net()));
                statement.addBatch();
            }
            statement.executeBatch();
        }

        return archiveId;
    }

    // ---------------- Read the archive (used by the Archive screen) ----------------

    /** Every archived employee, most recent removal first, with their records. */
    public List<ArchivedEmployee> findAll() throws SQLException {
        List<ArchivedEmployee> employees = new ArrayList<>();
        String sql = "SELECT id, employee_id, username, name, role, age, department_name, position_name, archived_at "
                + "FROM archived_employees ORDER BY archived_at DESC, id DESC";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                long archiveId = result.getLong("id");
                employees.add(new ArchivedEmployee(
                        archiveId,
                        result.getInt("employee_id"),
                        result.getString("username"),
                        result.getString("name"),
                        result.getString("role"),
                        result.getInt("age"),
                        result.getString("department_name"),
                        result.getString("position_name"),
                        result.getTimestamp("archived_at").toLocalDateTime(),
                        findWorkRecords(archiveId),
                        findPayrolls(archiveId)));
            }
        }
        return employees;
    }

    /** The work records kept for one archived employee. */
    public List<ArchivedEmployee.ArchivedWorkRecord> findWorkRecords(long archiveId) throws SQLException {
        List<ArchivedEmployee.ArchivedWorkRecord> records = new ArrayList<>();
        String sql = "SELECT record_id, month, year, hours_worked FROM archived_work_records "
                + "WHERE archive_id = ? ORDER BY year, month, record_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, archiveId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    records.add(new ArchivedEmployee.ArchivedWorkRecord(
                            result.getInt("record_id"),
                            result.getInt("month"),
                            result.getInt("year"),
                            result.getBigDecimal("hours_worked").doubleValue()));
                }
            }
        }
        return records;
    }

    /** The payrolls kept for one archived employee. */
    public List<ArchivedEmployee.ArchivedPayroll> findPayrolls(long archiveId) throws SQLException {
        List<ArchivedEmployee.ArchivedPayroll> payrolls = new ArrayList<>();
        String sql = "SELECT payroll_id, month, year, gross, tax, total_deductions, net FROM archived_payrolls "
                + "WHERE archive_id = ? ORDER BY year, month, payroll_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, archiveId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    payrolls.add(new ArchivedEmployee.ArchivedPayroll(
                            result.getInt("payroll_id"),
                            result.getInt("month"),
                            result.getInt("year"),
                            result.getBigDecimal("gross").doubleValue(),
                            result.getBigDecimal("tax").doubleValue(),
                            result.getBigDecimal("total_deductions").doubleValue(),
                            result.getBigDecimal("net").doubleValue()));
                }
            }
        }
        return payrolls;
    }
}
