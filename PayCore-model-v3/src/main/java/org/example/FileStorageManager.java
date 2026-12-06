package org.example;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FileStorageManager {
    private static final String DELIMITER = "|";
    private static final String SPLIT_REGEX = "\\|";
    private static final String DEDUCTION_SEP = ";";
    private static final String DEDUCTION_FIELD_SEP = "~";
    private static final String RECORD_SEP = ";";
    private static final String RECORD_FIELD_SEP = "~";

    private final Path storageDir;
    private final Path departmentsFile;
    private final Path positionsFile;
    private final Path employeesFile;
    private final Path workRecordsFile;
    private final Path payrollsFile;
    private final Path archiveEmployeesFile;

    public FileStorageManager(String directoryPath) {
        if (directoryPath == null || directoryPath.isBlank()) {
            throw new IllegalArgumentException("Storage directory path cannot be empty");
        }
        this.storageDir = Paths.get(directoryPath.trim());
        this.departmentsFile = storageDir.resolve("departments.txt");
        this.positionsFile = storageDir.resolve("positions.txt");
        this.employeesFile = storageDir.resolve("employees.txt");
        this.workRecordsFile = storageDir.resolve("work_records.txt");
        this.payrollsFile = storageDir.resolve("payrolls.txt");
        this.archiveEmployeesFile = storageDir.resolve("archive_employees.txt");
        ensureDirectoryExists();
    }

    private void ensureDirectoryExists() {
        try {
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to create storage directory: " + storageDir, e);
        }
    }

    public boolean hasExistingData() {
        return Files.exists(departmentsFile)
                || Files.exists(positionsFile)
                || Files.exists(employeesFile)
                || Files.exists(workRecordsFile)
                || Files.exists(payrollsFile);
    }

    // ---------------- Archive Removed Employee ----------------

    public void archiveEmployee(Employee employee, List<WorkRecord> empWorkRecords, List<Payroll> empPayrolls) {
        if (employee == null) {
            throw new IllegalArgumentException("Employee cannot be null");
        }
        ensureDirectoryExists();

        StringBuilder recordsEncoded = new StringBuilder();
        if (empWorkRecords != null) {
            for (int i = 0; i < empWorkRecords.size(); i++) {
                WorkRecord r = empWorkRecords.get(i);
                if (i > 0) recordsEncoded.append(RECORD_SEP);
                recordsEncoded.append(r.getRecordId())
                        .append(RECORD_FIELD_SEP).append(r.getMonth())
                        .append(RECORD_FIELD_SEP).append(r.getYear())
                        .append(RECORD_FIELD_SEP).append(r.getHoursWorked());
            }
        }

        StringBuilder payrollsEncoded = new StringBuilder();
        if (empPayrolls != null) {
            for (int i = 0; i < empPayrolls.size(); i++) {
                Payroll p = empPayrolls.get(i);
                if (i > 0) payrollsEncoded.append(RECORD_SEP);
                payrollsEncoded.append(p.getPayrollId())
                        .append(RECORD_FIELD_SEP).append(p.getMonth())
                        .append(RECORD_FIELD_SEP).append(p.getYear())
                        .append(RECORD_FIELD_SEP).append(p.getGrossSalary())
                        .append(RECORD_FIELD_SEP).append(p.getTaxAmount())
                        .append(RECORD_FIELD_SEP).append(p.getTotalDeductions())
                        .append(RECORD_FIELD_SEP).append(p.getNetSalary());
            }
        }

        String deptName = (employee.getDepartment() != null) ? employee.getDepartment().getDeptName() : "";
        String posTitle = (employee.getAssignedPosition() != null) ? employee.getAssignedPosition().getTitle() : "";

        String archiveLine = LocalDateTime.now() + DELIMITER
                + employee.getEmployeeId() + DELIMITER
                + sanitize(employee.getUsername()) + DELIMITER
                + sanitize(employee.getName()) + DELIMITER
                + sanitize(employee.getRole()) + DELIMITER
                + employee.getAge() + DELIMITER
                + sanitizeSubField(deptName) + DELIMITER
                + sanitizeSubField(posTitle) + DELIMITER
                + recordsEncoded + DELIMITER
                + payrollsEncoded;

        try (BufferedWriter writer = Files.newBufferedWriter(
                archiveEmployeesFile,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND)) {
            writer.write(archiveLine);
            writer.newLine();
        } catch (IOException e) {
            throw new RuntimeException("Failed to write archive file: " + archiveEmployeesFile, e);
        }
    }

    // ---------------- Save All ----------------

    public void saveAll(PayrollManager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("PayrollManager cannot be null");
        }
        ensureDirectoryExists();
        saveDepartments(manager.getAllDepartments());
        savePositions(manager.getAllJobPositions());
        saveEmployees(manager.getAllEmployees());
        saveWorkRecords(manager.getAllWorkRecords());
        savePayrolls(manager.getAllPayrolls());
    }

    private void saveDepartments(List<Department> departments) {
        List<String> lines = new ArrayList<>();
        for (Department d : departments) {
            lines.add(d.getDeptId() + DELIMITER + sanitize(d.getDeptName()));
        }
        writeLines(departmentsFile, lines);
    }

    private void savePositions(List<JobPosition> positions) {
        List<String> lines = new ArrayList<>();
        for (JobPosition p : positions) {
            lines.add(p.getPositionId() + DELIMITER
                    + sanitize(p.getTitle()) + DELIMITER
                    + p.getHourlyRate() + DELIMITER
                    + p.getAllowances());
        }
        writeLines(positionsFile, lines);
    }

    private void saveEmployees(List<Employee> employees) {
        List<String> lines = new ArrayList<>();
        for (Employee e : employees) {
            lines.add(e.getEmployeeId() + DELIMITER
                    + sanitize(e.getUsername()) + DELIMITER
                    + sanitize(e.getPasswordHash()) + DELIMITER
                    + sanitize(e.getRole()) + DELIMITER
                    + e.isActive() + DELIMITER
                    + sanitize(e.getName()) + DELIMITER
                    + e.getAge() + DELIMITER
                    + e.getDepartment().getDeptId() + DELIMITER
                    + e.getAssignedPosition().getPositionId());
        }
        writeLines(employeesFile, lines);
    }

    private void saveWorkRecords(List<WorkRecord> records) {
        List<String> lines = new ArrayList<>();
        for (WorkRecord r : records) {
            lines.add(r.getRecordId() + DELIMITER
                    + r.getEmployeeId() + DELIMITER
                    + r.getMonth() + DELIMITER
                    + r.getYear() + DELIMITER
                    + r.getHoursWorked());
        }
        writeLines(workRecordsFile, lines);
    }

    private void savePayrolls(List<Payroll> payrolls) {
        List<String> lines = new ArrayList<>();
        for (Payroll p : payrolls) {
            StringBuilder deductionsEncoded = new StringBuilder();
            List<Deduction> deductions = p.getDeductions();
            for (int i = 0; i < deductions.size(); i++) {
                Deduction d = deductions.get(i);
                if (i > 0) {
                    deductionsEncoded.append(DEDUCTION_SEP);
                }
                deductionsEncoded.append(d.getDeductionId())
                        .append(DEDUCTION_FIELD_SEP).append(sanitizeSubField(d.getType()))
                        .append(DEDUCTION_FIELD_SEP).append(d.getAmount())
                        .append(DEDUCTION_FIELD_SEP).append(sanitizeSubField(d.getDescription()));
            }

            lines.add(p.getPayrollId() + DELIMITER
                    + p.getEmployee().getEmployeeId() + DELIMITER
                    + p.getWorkRecord().getRecordId() + DELIMITER
                    + p.getJobPosition().getPositionId() + DELIMITER
                    + p.getMonth() + DELIMITER
                    + p.getYear() + DELIMITER
                    + p.getGrossSalary() + DELIMITER
                    + p.getTaxAmount() + DELIMITER
                    + p.getTotalDeductions() + DELIMITER
                    + p.getNetSalary() + DELIMITER
                    + deductionsEncoded);
        }
        writeLines(payrollsFile, lines);
    }

    // ---------------- Load All ----------------

    public void loadAll(PayrollManager manager) {
        if (manager == null) {
            throw new IllegalArgumentException("PayrollManager cannot be null");
        }
        loadDepartments(manager);
        loadPositions(manager);
        loadEmployees(manager);
        loadWorkRecords(manager);
        loadPayrolls(manager);
    }

    private void loadDepartments(PayrollManager manager) {
        for (String line : readLines(departmentsFile)) {
            String[] parts = line.split(SPLIT_REGEX, -1);
            if (parts.length < 2) continue;
            int deptId = Integer.parseInt(parts[0].trim());
            String deptName = parts[1].trim();
            manager.restoreDepartment(new Department(deptId, deptName));
        }
    }

    private void loadPositions(PayrollManager manager) {
        for (String line : readLines(positionsFile)) {
            String[] parts = line.split(SPLIT_REGEX, -1);
            if (parts.length < 4) continue;
            int positionId = Integer.parseInt(parts[0].trim());
            String title = parts[1].trim();
            double hourlyRate = Double.parseDouble(parts[2].trim());
            double allowances = Double.parseDouble(parts[3].trim());
            manager.restoreJobPosition(new JobPosition(positionId, title, hourlyRate, allowances));
        }
    }

    private void loadEmployees(PayrollManager manager) {
        for (String line : readLines(employeesFile)) {
            String[] parts = line.split(SPLIT_REGEX, -1);
            if (parts.length < 9) continue;
            int employeeId = Integer.parseInt(parts[0].trim());
            String username = parts[1].trim();
            String passwordHash = parts[2].trim();
            String role = parts[3].trim();
            boolean isActive = Boolean.parseBoolean(parts[4].trim());
            String name = parts[5].trim();
            int age = Integer.parseInt(parts[6].trim());
            int deptId = Integer.parseInt(parts[7].trim());
            int positionId = Integer.parseInt(parts[8].trim());

            Department dept = manager.findDepartment(deptId);
            JobPosition pos = manager.findJobPosition(positionId);
            if (dept == null || pos == null) {
                throw new IllegalStateException("Corrupted employee record (missing department or position) for ID: " + employeeId);
            }

            Employee emp = new Employee(username, "TempPass@1", role, isActive, employeeId, name, dept, age, pos);
            emp.setPasswordHash(passwordHash);
            manager.restoreEmployee(emp);
        }
    }

    private void loadWorkRecords(PayrollManager manager) {
        for (String line : readLines(workRecordsFile)) {
            String[] parts = line.split(SPLIT_REGEX, -1);
            if (parts.length < 5) continue;
            int recordId = Integer.parseInt(parts[0].trim());
            int employeeId = Integer.parseInt(parts[1].trim());
            int month = Integer.parseInt(parts[2].trim());
            int year = Integer.parseInt(parts[3].trim());
            double hoursWorked = Double.parseDouble(parts[4].trim());

            WorkRecord record = new WorkRecord(recordId, employeeId, month, year, hoursWorked);
            manager.restoreWorkRecord(employeeId, record);
        }
    }

    private void loadPayrolls(PayrollManager manager) {
        int maxPayrollId = 0;
        for (String line : readLines(payrollsFile)) {
            String[] parts = line.split(SPLIT_REGEX, -1);
            if (parts.length < 10) continue;

            int payrollId = Integer.parseInt(parts[0].trim());
            int employeeId = Integer.parseInt(parts[1].trim());
            int recordId = Integer.parseInt(parts[2].trim());
            int positionId = Integer.parseInt(parts[3].trim());
            double grossSalary = Double.parseDouble(parts[6].trim());
            double taxAmount = Double.parseDouble(parts[7].trim());
            double totalDeductions = Double.parseDouble(parts[8].trim());
            double netSalary = Double.parseDouble(parts[9].trim());

            Employee emp = manager.findEmployee(employeeId);
            WorkRecord record = manager.findWorkRecordById(recordId);
            JobPosition jp = manager.findJobPosition(positionId);
            if (emp == null || record == null || jp == null) {
                throw new IllegalStateException("Corrupted payroll record (missing reference) for Payroll ID: " + payrollId);
            }

            List<Deduction> deductions = new ArrayList<>();
            if (parts.length >= 11 && !parts[10].isBlank()) {
                String[] rawDeductions = parts[10].split(DEDUCTION_SEP);
                for (String raw : rawDeductions) {
                    if (raw.isBlank()) continue;
                    String[] dParts = raw.split(DEDUCTION_FIELD_SEP, -1);
                    if (dParts.length < 4) continue;
                    int deductionId = Integer.parseInt(dParts[0].trim());
                    String type = dParts[1].trim();
                    double amount = Double.parseDouble(dParts[2].trim());
                    String description = dParts[3].trim();
                    deductions.add(new Deduction(deductionId, type, amount, description));
                }
            }

            Payroll payroll = new Payroll(
                    payrollId, emp, record,
                    manager.getTaxCalculator(), manager.getBonus(), jp,
                    grossSalary, taxAmount, totalDeductions, netSalary, deductions
            );
            manager.restorePayroll(payroll);

            if (payrollId > maxPayrollId) {
                maxPayrollId = payrollId;
            }
        }

        if (maxPayrollId >= manager.getNextPayrollId()) {
            manager.setNextPayrollId(maxPayrollId + 1);
        }
    }

    // ---------------- Low-Level I/O Helpers ----------------

    private void writeLines(Path file, List<String> lines) {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write storage file: " + file, e);
        }
    }

    private List<String> readLines(Path file) {
        List<String> lines = new ArrayList<>();
        if (!Files.exists(file)) {
            return lines;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read storage file: " + file, e);
        }
        return lines;
    }

    private String sanitize(String value) {
        if (value == null) return "";
        return value.replace("|", "/").replace("\n", " ").replace("\r", " ").trim();
    }

    private String sanitizeSubField(String value) {
        return sanitize(value).replace(";", ",").replace("~", "-");
    }
}