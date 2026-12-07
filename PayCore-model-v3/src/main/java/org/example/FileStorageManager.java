package org.example;

import org.example.db.ArchiveDao;
import org.example.db.DatabaseConfig;
import org.example.db.DatabaseConnection;
import org.example.db.DatabaseErrorReporter;
import org.example.db.DatabaseUnavailableException;
import org.example.db.DeductionDao;
import org.example.db.DepartmentDao;
import org.example.db.EmployeeDao;
import org.example.db.PayrollDao;
import org.example.db.PositionDao;
import org.example.db.WorkRecordDao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The storage layer of the application: the only class that talks to the
 * database.
 *
 * The public methods are the same as in the text-file version, so
 * PayrollManager and every screen keep working without any change:
 * hasExistingData(), loadAll(), saveAll() and archiveEmployee().
 *
 * The class name is kept on purpose. PayrollManager.enablePersistence()
 * creates it by name, so renaming it would mean editing PayrollManager.
 *
 * The String that enablePersistence() passes in is no longer used. The
 * connection settings come from src/main/resources/db.properties or the
 * PAYCORE_DB_* environment variables; see DatabaseConfig.
 */
public class FileStorageManager {

    /**
     * Password used only while an Employee is being rebuilt from a row.
     * The real hash is set on the next line with setPasswordHash().
     */
    private static final String REBUILD_PASSWORD = "TempPass@1";

    private final DatabaseConfig config;

    /**
     * Kept for compatibility with PayrollManager.enablePersistence(String).
     * The directory path is ignored: the data now lives in PostgreSQL.
     */
    public FileStorageManager(String directoryPath) {
        this(DatabaseConfig.load());
    }

    public FileStorageManager(DatabaseConfig config) {
        this.config = (config == null) ? DatabaseConfig.load() : config;
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    // ---------------- Startup check ----------------

    /**
     * True when the database already holds data. This is the first call
     * PayrollManager makes, so it is also where a missing server or a
     * missing schema is reported to the user.
     */
    public boolean hasExistingData() {
        try (Connection connection = DatabaseConnection.open(config)) {
            return countRows(connection) > 0;
        } catch (DatabaseUnavailableException e) {
            DatabaseErrorReporter.reportStartupFailure(e.getMessage());
            throw e;
        } catch (SQLException e) {
            RuntimeException wrapped = databaseError("checking for existing data", e);
            DatabaseErrorReporter.reportStartupFailure(wrapped.getMessage());
            throw wrapped;
        }
    }

    private int countRows(Connection connection) throws SQLException {
        String sql = "SELECT (SELECT count(*) FROM departments)"
                + " + (SELECT count(*) FROM positions)"
                + " + (SELECT count(*) FROM employees)"
                + " + (SELECT count(*) FROM work_records)"
                + " + (SELECT count(*) FROM payrolls)";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    // ---------------- Archive Removed Employee ----------------

    /**
     * Copies a removed employee and their history into the archive tables.
     * PayrollManager calls this before it deletes the employee from memory.
     */
    public void archiveEmployee(Employee employee, List<WorkRecord> empWorkRecords, List<Payroll> empPayrolls) {
        if (employee == null) {
            throw new IllegalArgumentException("Employee cannot be null");
        }

        List<WorkRecordDao.Row> records = new ArrayList<>();
        if (empWorkRecords != null) {
            for (WorkRecord record : empWorkRecords) {
                records.add(new WorkRecordDao.Row(
                        record.getRecordId(),
                        record.getEmployeeId(),
                        record.getMonth(),
                        record.getYear(),
                        record.getHoursWorked()));
            }
        }

        List<PayrollDao.Row> payrolls = new ArrayList<>();
        if (empPayrolls != null) {
            for (Payroll payroll : empPayrolls) {
                payrolls.add(new PayrollDao.Row(
                        payroll.getPayrollId(),
                        payroll.getEmployee().getEmployeeId(),
                        payroll.getWorkRecord().getRecordId(),
                        payroll.getJobPosition().getPositionId(),
                        payroll.getMonth(),
                        payroll.getYear(),
                        payroll.getGrossSalary(),
                        payroll.getTaxAmount(),
                        payroll.getTotalDeductions(),
                        payroll.getNetSalary(),
                        payroll.getBonusAmount()));
            }
        }

        ArchiveDao.EmployeeSnapshot snapshot = new ArchiveDao.EmployeeSnapshot(
                employee.getEmployeeId(),
                employee.getUsername(),
                employee.getName(),
                employee.getRole(),
                employee.getAge(),
                employee.getDepartment() == null ? null : employee.getDepartment().getDeptName(),
                employee.getAssignedPosition() == null ? null : employee.getAssignedPosition().getTitle(),
                records,
                payrolls);

        try (Connection connection = DatabaseConnection.open(config)) {
            new ArchiveDao(connection).insert(snapshot);
        } catch (SQLException e) {
            throw databaseError("archiving employee " + employee.getEmployeeId(), e);
        }
    }

    // ---------------- Read the archive ----------------

    /** The archived employees, most recent removal first, with their records. Read only. */
    public List<ArchivedEmployee> loadArchivedEmployees() {
        try (Connection connection = DatabaseConnection.open(config)) {
            return new ArchiveDao(connection).findAll();
        } catch (SQLException e) {
            throw databaseError("reading the archive", e);
        }
    }

    // ---------------- Save All ----------------

    /**
     * Writes the whole in-memory model to the database in one transaction:
     * delete the old rows, insert the current ones. If anything fails,
     * nothing is changed, so the database is never half written.
     */
    public void saveAll(PayrollManager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("PayrollManager cannot be null");
        }
        try (Connection connection = DatabaseConnection.open(config)) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                // Delete children first, then the rows they point at.
                new DeductionDao(connection).deleteAll();
                new PayrollDao(connection).deleteAll();
                new WorkRecordDao(connection).deleteAll();
                new EmployeeDao(connection).deleteAll();
                new PositionDao(connection).deleteAll();
                new DepartmentDao(connection).deleteAll();

                // Insert parents first, then the rows that point at them.
                DepartmentDao departments = new DepartmentDao(connection);
                for (Department department : manager.getAllDepartments()) {
                    departments.insert(new DepartmentDao.Row(department.getDeptId(), department.getDeptName()));
                }

                PositionDao positions = new PositionDao(connection);
                for (JobPosition position : manager.getAllJobPositions()) {
                    positions.insert(new PositionDao.Row(
                            position.getPositionId(),
                            position.getTitle(),
                            position.getHourlyRate(),
                            position.getAllowances()));
                }

                EmployeeDao employees = new EmployeeDao(connection);
                for (Employee employee : manager.getAllEmployees()) {
                    employees.insert(new EmployeeDao.Row(
                            employee.getEmployeeId(),
                            employee.getUsername(),
                            employee.getPasswordHash(),
                            employee.getRole(),
                            employee.isActive(),
                            employee.getName(),
                            employee.getAge(),
                            employee.getDepartment().getDeptId(),
                            employee.getAssignedPosition().getPositionId()));
                }

                WorkRecordDao workRecords = new WorkRecordDao(connection);
                for (WorkRecord record : manager.getAllWorkRecords()) {
                    workRecords.insert(new WorkRecordDao.Row(
                            record.getRecordId(),
                            record.getEmployeeId(),
                            record.getMonth(),
                            record.getYear(),
                            record.getHoursWorked()));
                }

                PayrollDao payrolls = new PayrollDao(connection);
                DeductionDao deductions = new DeductionDao(connection);
                for (Payroll payroll : manager.getAllPayrolls()) {
                    payrolls.insert(new PayrollDao.Row(
                            payroll.getPayrollId(),
                            payroll.getEmployee().getEmployeeId(),
                            payroll.getWorkRecord().getRecordId(),
                            payroll.getJobPosition().getPositionId(),
                            payroll.getMonth(),
                            payroll.getYear(),
                            payroll.getGrossSalary(),
                            payroll.getTaxAmount(),
                            payroll.getTotalDeductions(),
                            payroll.getNetSalary(),
                            payroll.getBonusAmount()));
                    for (Deduction deduction : payroll.getDeductions()) {
                        deductions.insert(new DeductionDao.Row(
                                deduction.getDeductionId(),
                                payroll.getPayrollId(),
                                deduction.getType(),
                                deduction.getAmount(),
                                deduction.getDescription()));
                    }
                }

                connection.commit();
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailed) {
                    // Nothing more to do: the original error is the useful one.
                }
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw databaseError("saving the data", e);
        }
    }

    // ---------------- Load All ----------------

    /**
     * Rebuilds the in-memory model from the database. The order matters:
     * departments and positions before employees, employees before work
     * records, work records before payrolls.
     */
    public void loadAll(PayrollManager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("PayrollManager cannot be null");
        }
        try (Connection connection = DatabaseConnection.open(config)) {

            for (DepartmentDao.Row row : new DepartmentDao(connection).findAll()) {
                manager.restoreDepartment(new Department(row.id(), row.name()));
            }

            for (PositionDao.Row row : new PositionDao(connection).findAll()) {
                manager.restoreJobPosition(new JobPosition(
                        row.id(), row.title(), row.hourlyRate(), row.allowances()));
            }

            for (EmployeeDao.Row row : new EmployeeDao(connection).findAll()) {
                Department department = manager.findDepartment(row.departmentId());
                JobPosition position = manager.findJobPosition(row.positionId());
                if (department == null || position == null) {
                    throw new IllegalStateException(
                            "Employee " + row.id() + " points to a department or position that no longer exists");
                }
                Employee employee = new Employee(
                        row.username(), REBUILD_PASSWORD, row.role(), row.active(),
                        row.id(), row.name(), department, row.age(), position);
                employee.setPasswordHash(row.passwordHash());
                manager.restoreEmployee(employee);
            }

            for (WorkRecordDao.Row row : new WorkRecordDao(connection).findAll()) {
                WorkRecord record = new WorkRecord(
                        row.id(), row.employeeId(), row.month(), row.year(), row.hoursWorked());
                manager.restoreWorkRecord(row.employeeId(), record);
            }

            Map<Integer, List<Deduction>> deductionsByPayroll = new HashMap<>();
            for (DeductionDao.Row row : new DeductionDao(connection).findAll()) {
                deductionsByPayroll
                        .computeIfAbsent(row.payrollId(), key -> new ArrayList<>())
                        .add(new Deduction(row.id(), row.type(), row.amount(), row.description()));
            }

            int maxPayrollId = 0;
            for (PayrollDao.Row row : new PayrollDao(connection).findAll()) {
                Employee employee = manager.findEmployee(row.employeeId());
                WorkRecord record = manager.findWorkRecordById(row.workRecordId());
                JobPosition position = manager.findJobPosition(row.positionId());
                if (employee == null || record == null || position == null) {
                    throw new IllegalStateException(
                            "Payroll " + row.id() + " points to an employee, work record or position that no longer exists");
                }
                Payroll payroll = new Payroll(
                        row.id(), employee, record,
                        manager.getTaxCalculator(), manager.getBonus(), position,
                        row.gross(), row.tax(), row.totalDeductions(), row.net(), row.bonus(),
                        deductionsByPayroll.getOrDefault(row.id(), new ArrayList<>()));
                manager.restorePayroll(payroll);
                if (row.id() > maxPayrollId) {
                    maxPayrollId = row.id();
                }
            }

            if (maxPayrollId >= manager.getNextPayrollId()) {
                manager.setNextPayrollId(maxPayrollId + 1);
            }
        } catch (DatabaseUnavailableException e) {
            DatabaseErrorReporter.reportStartupFailure(e.getMessage());
            throw e;
        } catch (SQLException e) {
            RuntimeException wrapped = databaseError("loading the data", e);
            DatabaseErrorReporter.reportStartupFailure(wrapped.getMessage());
            throw wrapped;
        }
    }

    // ---------------- Error messages ----------------

    private RuntimeException databaseError(String action, SQLException e) {
        StringBuilder message = new StringBuilder();
        message.append("Database error while ").append(action).append(".\n\n")
                .append(config.describe()).append("\n\n")
                .append("Reason: ")
                .append(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());

        // 42P01 = undefined_table: the schema was never run on this database.
        if ("42P01".equals(e.getSQLState())) {
            message.append("\n\nThe tables are missing. Run the schema once:\n")
                    .append("  psql -U postgres -d payroll_db -f db/schema.sql");
        }
        return new RuntimeException(message.toString(), e);
    }
}
