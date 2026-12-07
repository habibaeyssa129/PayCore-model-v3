package org.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PayrollManager {
    public static final double STANDARD_MONTHLY_HOURS = 160.0;
    public static final double STANDARD_HOURS_PER_DAY = 8.0;

    private List<Employee> employees;
    private List<Department> departments;
    private List<JobPosition> jobPositions;
    private List<Payroll> payrolls;
    private List<WorkRecord> workRecords;

    // Session tracking
    private Employee currentUser;

    // Persistence
    private FileStorageManager storage;
    private boolean isLoading = false;

    // Dependencies used when creating payrolls
    private TaxCalculator taxCalculator;
    private Bonus bonus; // optional, can be null

    private int nextPayrollId = 1;
    private int nextReportId = 1;

    public PayrollManager(TaxCalculator taxCalculator, Bonus bonus) {
        if (taxCalculator == null) {
            throw new IllegalArgumentException("TaxCalculator cannot be null");
        }
        this.employees = new ArrayList<>();
        this.departments = new ArrayList<>();
        this.jobPositions = new ArrayList<>();
        this.payrolls = new ArrayList<>();
        this.workRecords = new ArrayList<>();
        this.taxCalculator = taxCalculator;
        this.bonus = bonus;
        this.currentUser = null;
    }

    // ---------------- Persistence (PostgreSQL Database) ----------------

    public void enablePersistence(String directoryPath) {
        this.storage = new FileStorageManager(directoryPath);
        if (this.storage.hasExistingData()) {
            this.isLoading = true;
            try {
                this.employees.clear();
                this.departments.clear();
                this.jobPositions.clear();
                this.payrolls.clear();
                this.workRecords.clear();
                this.storage.loadAll(this);
            } finally {
                this.isLoading = false;
            }
        } else {
            autoSave();
        }
    }

    public boolean isPersistenceEnabled() {
        return storage != null;
    }

    public void saveData() {
        if (storage != null) {
            storage.saveAll(this);
        }
    }

    /** Employees who were removed, with the records kept for them. Read only. */
    public List<ArchivedEmployee> getArchivedEmployees() {
        if (storage == null) {
            return new ArrayList<>();
        }
        return storage.loadArchivedEmployees();
    }

    private void autoSave() {
        if (storage != null && !isLoading) {
            storage.saveAll(this);
        }
    }

    // Internal restoration helpers used by FileStorageManager
    void restoreDepartment(Department department) {
        if (findDepartment(department.getDeptId()) == null) {
            departments.add(department);
        }
    }

    void restoreJobPosition(JobPosition position) {
        if (findJobPosition(position.getPositionId()) == null) {
            jobPositions.add(position);
        }
    }

    void restoreEmployee(Employee employee) {
        if (findEmployee(employee.getEmployeeId()) == null) {
            employees.add(employee);
        }
    }

    void restoreWorkRecord(int employeeId, WorkRecord record) {
        Employee emp = findEmployee(employeeId);
        if (emp == null) {
            throw new IllegalStateException("Employee not found while loading work record: " + employeeId);
        }
        emp.addWorkRecord(record);
        workRecords.add(record);
    }

    void restorePayroll(Payroll payroll) {
        payroll.getEmployee().addPayroll(payroll);
        payrolls.add(payroll);
    }

    TaxCalculator getTaxCalculator() {
        return taxCalculator;
    }

    Bonus getBonus() {
        return bonus;
    }

    int getNextPayrollId() {
        return nextPayrollId;
    }

    void setNextPayrollId(int nextPayrollId) {
        if (nextPayrollId > 0) {
            this.nextPayrollId = nextPayrollId;
        }
    }

    // ---------------- Authentication & Session ----------------

    public LoginResult login(String username, String plainPassword) {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isEmpty()) {
            return new LoginResult(
                    LoginResult.Status.INVALID_INPUT,
                    "Username and password cannot be empty",
                    null
            );
        }

        Employee employee = findEmployeeByUsername(username);
        if (employee == null) {
            return new LoginResult(
                    LoginResult.Status.USER_NOT_FOUND,
                    "Username not found",
                    null
            );
        }

        if (!employee.verifyPassword(plainPassword)) {
            return new LoginResult(
                    LoginResult.Status.INVALID_PASSWORD,
                    "Incorrect password",
                    null
            );
        }

        if (!employee.isActive()) {
            return new LoginResult(
                    LoginResult.Status.ACCOUNT_INACTIVE,
                    "Account is inactive. Please contact an administrator",
                    null
            );
        }

        this.currentUser = employee;
        return new LoginResult(
                LoginResult.Status.SUCCESS,
                "Login successful",
                employee
        );
    }

    public void logout() {
        this.currentUser = null;
    }

    public Employee getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isCurrentUserManager() {
        if (currentUser == null) {
            return false;
        }
        return "Manager".equalsIgnoreCase(currentUser.getRole())
                || "Manager".equalsIgnoreCase(currentUser.getAssignedPosition().getTitle());
    }

    // ---------------- Departments ----------------

    public Department createDepartment(int deptId, String deptName) {
        Department department = new Department(deptId, deptName);
        addDepartment(department);
        return department;
    }

    public void addDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("Department cannot be null");
        }
        if (findDepartment(department.getDeptId()) != null) {
            throw new IllegalArgumentException("Department ID already exists: " + department.getDeptId());
        }
        if (findDepartmentByName(department.getDeptName()) != null) {
            throw new IllegalArgumentException("Department name already exists: " + department.getDeptName());
        }
        departments.add(department);
        autoSave();
    }

    public void updateDepartment(int deptId, String newDeptName) {
        Department department = findDepartment(deptId);
        if (department == null) {
            throw new IllegalArgumentException("Department not found: " + deptId);
        }
        Department existingWithName = findDepartmentByName(newDeptName);
        if (existingWithName != null && existingWithName.getDeptId() != deptId) {
            throw new IllegalArgumentException("Department name already exists: " + newDeptName);
        }
        department.setDeptName(newDeptName);
        autoSave();
    }

    public void removeDepartment(int deptId) {
        Department department = findDepartment(deptId);
        if (department == null) {
            throw new IllegalArgumentException("Department not found: " + deptId);
        }
        for (Employee e : employees) {
            if (e.getDepartment() != null && e.getDepartment().getDeptId() == deptId) {
                throw new IllegalStateException(
                        "Cannot remove department with assigned employees: " + department.getDeptName());
            }
        }
        departments.remove(department);
        autoSave();
    }

    public Department findDepartment(int deptId) {
        for (Department d : departments) {
            if (d.getDeptId() == deptId) {
                return d;
            }
        }
        return null;
    }

    public Department findDepartmentByName(String deptName) {
        if (deptName == null || deptName.isBlank()) {
            return null;
        }
        String target = deptName.trim();
        for (Department d : departments) {
            if (d.getDeptName().equalsIgnoreCase(target)) {
                return d;
            }
        }
        return null;
    }

    public List<Department> getAllDepartments() {
        return new ArrayList<>(departments);
    }

    // ---------------- Job Positions ----------------

    public JobPosition createJobPosition(int positionId, String title, double hourlyRate, double allowances) {
        JobPosition position = new JobPosition(positionId, title, hourlyRate, allowances);
        addJobPosition(position);
        return position;
    }

    public void addJobPosition(JobPosition position) {
        if (position == null) {
            throw new IllegalArgumentException("JobPosition cannot be null");
        }
        if (findJobPosition(position.getPositionId()) != null) {
            throw new IllegalArgumentException("JobPosition ID already exists: " + position.getPositionId());
        }
        jobPositions.add(position);
        autoSave();
    }

    public void updateJobPosition(int positionId, double newHourlyRate, double newAllowances) {
        JobPosition position = findJobPosition(positionId);
        if (position == null) {
            throw new IllegalArgumentException("JobPosition not found: " + positionId);
        }
        position.setHourlyRate(newHourlyRate);
        position.setAllowances(newAllowances);
        autoSave();
    }

    public void removeJobPosition(int positionId) {
        JobPosition position = findJobPosition(positionId);
        if (position == null) {
            throw new IllegalArgumentException("JobPosition not found: " + positionId);
        }
        for (Employee e : employees) {
            if (e.getAssignedPosition() != null && e.getAssignedPosition().getPositionId() == positionId) {
                throw new IllegalStateException(
                        "Cannot remove job position assigned to employees: " + position.getTitle());
            }
        }
        for (Payroll p : payrolls) {
            if (p.getJobPosition() != null && p.getJobPosition().getPositionId() == positionId) {
                throw new IllegalStateException(
                        "Cannot remove job position used by payrolls: " + position.getTitle());
            }
        }
        jobPositions.remove(position);
        autoSave();
    }

    public JobPosition findJobPosition(int positionId) {
        for (JobPosition p : jobPositions) {
            if (p.getPositionId() == positionId) {
                return p;
            }
        }
        return null;
    }

    public List<JobPosition> getAllJobPositions() {
        return new ArrayList<>(jobPositions);
    }

    // ---------------- Registration & Employees ----------------

    public boolean isUsernameTaken(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        String target = username.trim();
        for (Employee e : employees) {
            if (e.getUsername().equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    public Employee findEmployeeByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        String target = username.trim();
        for (Employee e : employees) {
            if (e.getUsername().equalsIgnoreCase(target)) {
                return e;
            }
        }
        return null;
    }

    public Employee registerEmployee(String username, String plainPassword, String role, boolean isActive,
                                     int employeeId, String name, Department department, int age,
                                     JobPosition assignedPosition) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        if (isUsernameTaken(username)) {
            throw new IllegalArgumentException("Username is already taken: " + username.trim());
        }
        if (findEmployee(employeeId) != null) {
            throw new IllegalArgumentException("Employee ID already exists: " + employeeId);
        }

        // Build the employee first: if the constructor rejects the details,
        // nothing has been added to the lists yet.
        Employee newEmployee = new Employee(
                username, plainPassword, role, isActive,
                employeeId, name, department, age, assignedPosition
        );

        if (department != null && findDepartment(department.getDeptId()) == null) {
            departments.add(department);
        }
        if (assignedPosition != null && findJobPosition(assignedPosition.getPositionId()) == null) {
            jobPositions.add(assignedPosition);
        }

        employees.add(newEmployee);
        autoSave();
        return newEmployee;}

    public void addEmployee(Employee employee) {
        if (employee == null) {
            throw new IllegalArgumentException("Employee cannot be null");
        }
        if (findEmployee(employee.getEmployeeId()) != null) {
            throw new IllegalArgumentException(
                    "Employee already exists: " + employee.getEmployeeId());
        }
        if (isUsernameTaken(employee.getUsername())) {
            throw new IllegalArgumentException(
                    "Username is already taken: " + employee.getUsername());
        }
        if (employee.getDepartment() != null && findDepartment(employee.getDepartment().getDeptId()) == null) {
            departments.add(employee.getDepartment());
        }
        if (employee.getAssignedPosition() != null && findJobPosition(employee.getAssignedPosition().getPositionId()) == null) {
            jobPositions.add(employee.getAssignedPosition());
        }
        employees.add(employee);
        autoSave();
    }

    public void updateEmployee(Employee employee) {
        if (employee == null) {
            throw new IllegalArgumentException("Employee cannot be null");
        }
        for (Employee existing : employees) {
            if (existing.getEmployeeId() != employee.getEmployeeId()
                    && existing.getUsername().equalsIgnoreCase(employee.getUsername())) {
                throw new IllegalArgumentException(
                        "Username is already taken: " + employee.getUsername());
            }
        }
        for (int i = 0; i < employees.size(); i++) {
            if (employees.get(i).getEmployeeId() == employee.getEmployeeId()) {
                employees.set(i, employee);
                if (currentUser != null && currentUser.getEmployeeId() == employee.getEmployeeId()) {
                    currentUser = employee;
                }
                autoSave();
                return;
            }
        }
        throw new IllegalArgumentException(
                "Employee not found: " + employee.getEmployeeId());
    }

    public void removeEmployee(int employeeId) {
        Employee e = findEmployee(employeeId);
        if (e == null) {
            throw new IllegalArgumentException("Employee not found: " + employeeId);
        }
        //to ignore remove the manager
        if (currentUser != null && currentUser.getEmployeeId() == employeeId) {
            throw new IllegalStateException("You cannot remove the account you are signed in with");
        }

        List<WorkRecord> empRecords = new ArrayList<>();
        for (WorkRecord r : workRecords) {
            if (r.getEmployeeId() == employeeId) {
                empRecords.add(r);
            }
        }

        List<Payroll> empPayrolls = new ArrayList<>();
        for (Payroll p : payrolls) {
            if (p.getEmployee().getEmployeeId() == employeeId) {
                empPayrolls.add(p);
            }
        }

        if (storage != null) {
            storage.archiveEmployee(e, empRecords, empPayrolls);
        }

        workRecords.removeAll(empRecords);
        payrolls.removeAll(empPayrolls);
        employees.remove(e);

        if (currentUser != null && currentUser.getEmployeeId() == employeeId) {
            currentUser = null;
        }
        autoSave();
    }

    public Employee findEmployee(int employeeId) {
        for (Employee e : employees) {
            if (e.getEmployeeId() == employeeId) {
                return e;
            }
        }
        return null;
    }

    public List<Employee> getAllEmployees() {
        return new ArrayList<>(employees);
    }

    // ---------------- Work records ----------------

    public void addWorkRecord(int employeeId, WorkRecord record) {

        if (findEmployee(employeeId) == null) {
            throw new IllegalArgumentException("Employee not found");
        }

        if (record == null) {
            throw new IllegalArgumentException("WorkRecord cannot be null");
        }

        if (record.getEmployeeId() != employeeId) {
            throw new IllegalArgumentException("Employee ID mismatch");
        }

        if (findWorkRecord(employeeId, record.getMonth(), record.getYear()) != null) {
            throw new IllegalArgumentException("WorkRecord already exists");
        }

        Employee employee = findEmployee(employeeId);
        employee.addWorkRecord(record);
        workRecords.add(record);
        autoSave();
    }

    public WorkRecord findWorkRecord(int employeeId, int month, int year) {

        for (WorkRecord r : workRecords) {

            if (r.getEmployeeId() == employeeId &&
                    r.getMonth() == month &&
                    r.getYear() == year) {

                return r;
            }
        }

        return null;
    }

    public WorkRecord findWorkRecordById(int recordId) {
        for (WorkRecord r : workRecords) {
            if (r.getRecordId() == recordId) {
                return r;
            }
        }
        return null;
    }

    public List<WorkRecord> getAllWorkRecords() {
        return new ArrayList<>(workRecords);
    }

    // ---------------- Payroll ----------------

    public Payroll processPayroll(int employeeId, int month, int year) {
        return processPayroll(employeeId, month, year, new ArrayList<>());
    }

    public Payroll processPayroll(int employeeId, int month, int year,
                                  List<Deduction> deductions) {
        if (month < 1 || month > 12 || year <= 0) {
            throw new IllegalArgumentException("Invalid month or year");
        }

        if (deductions == null) {
            throw new IllegalArgumentException("Deductions cannot be null");
        }

        for (Deduction d : deductions) {
            if (d == null) {
                throw new IllegalArgumentException("Deduction cannot be null");
            }
        }

        Employee employee = findEmployee(employeeId);
        if (employee == null) {
            throw new IllegalArgumentException("Employee not found: " + employeeId);
        }
        if (!employee.isActive()) {
            throw new IllegalStateException(
                    "Employee account is inactive: " + employee.getName());
        }
        WorkRecord record = findWorkRecord(employeeId, month, year);
        if (record == null) {
            throw new IllegalStateException("No work record for employee "
                    + employeeId + " in " + month + "/" + year);
        }
        if (findPayroll(employeeId, month, year) != null) {
            throw new IllegalStateException("Payroll already processed for "
                    + month + "/" + year);
        }

        Payroll payroll = new Payroll(nextPayrollId++, employee, record, taxCalculator, bonus, employee.getAssignedPosition());
        for (Deduction d : deductions) {
            payroll.addDeduction(d);
        }
        payroll.calculateNetSalary();
        if (payroll.getNetSalary() < 0) {
            throw new IllegalArgumentException("Deductions are larger than the gross salary");
        }
        employee.addPayroll(payroll);
        payrolls.add(payroll);
        autoSave();
        return payroll;
    }

    public Payroll findPayroll(int employeeId, int month, int year) {
        for (Payroll p : payrolls) {
            if (p.getEmployee().getEmployeeId() == employeeId
                    && p.getMonth() == month && p.getYear() == year) {
                return p;
            }
        }
        return null;
    }

    public List<Payroll> getAllPayrolls() {
        return new ArrayList<>(payrolls);
    }

    // ---------------- Reports ----------------

    public FinancialReport generateMonthlyReport(int month, int year) {

        if (month < 1 || month > 12 || year <= 0) {
            throw new IllegalArgumentException("Invalid month or year");
        }

        FinancialReport report = new FinancialReport(
                payrolls,
                nextReportId++,
                "Monthly",
                month,
                year
        );
        report.addArchivedEmployees(getArchivedEmployees());

        return report;
    }

    public FinancialReport generateAnnualReport(int year) {

        if (year <= 0) {
            throw new IllegalArgumentException("Invalid year");
        }
        FinancialReport report = new FinancialReport(
                payrolls,
                nextReportId++,
                "Annual",
                0,
                year
        );
        report.addArchivedEmployees(getArchivedEmployees());
        return report;
    }

    public TaxSummary generateTaxSummary(int employeeId, int year) {

        if (year <= 0) {
            throw new IllegalArgumentException("Invalid year");
        }
        Employee employee = findEmployee(employeeId);

        if (employee == null) {
            throw new IllegalArgumentException("Employee not found");
        }
        return new TaxSummary(employee, year);
    }

    // ---------------- Sorting, Filtering & Manager Comparisons ----------------

    private List<EmployeeComparison> buildMonthlyComparisons(int month, int year) {
        if (month < 1 || month > 12 || year <= 0) {
            throw new IllegalArgumentException("Invalid month or year");
        }

        List<EmployeeComparison> results = new ArrayList<>();
        for (Employee e : employees) {
            WorkRecord record = findWorkRecord(e.getEmployeeId(), month, year);
            double hoursWorked = (record != null) ? record.getHoursWorked() : 0.0;
            double absentHours = Math.max(0.0, STANDARD_MONTHLY_HOURS - hoursWorked);
            double absentDays = absentHours / STANDARD_HOURS_PER_DAY;
            double overtimeHours = Math.max(0.0, hoursWorked - STANDARD_MONTHLY_HOURS);

            Payroll payroll = findPayroll(e.getEmployeeId(), month, year);
            double netSalary = (payroll != null) ? payroll.getNetSalary() : 0.0;

            results.add(new EmployeeComparison(
                    e, hoursWorked, absentHours, absentDays, overtimeHours, netSalary
            ));
        }
        return results;
    }

    public List<EmployeeComparison> getEmployeesSortedByHours(int month, int year, boolean descending) {
        List<EmployeeComparison> results = buildMonthlyComparisons(month, year);
        Comparator<EmployeeComparison> comparator = Comparator.comparingDouble(EmployeeComparison::getHoursWorked);
        if (descending) {
            comparator = comparator.reversed();
        }
        results.sort(comparator);
        return results;
    }

    public List<EmployeeComparison> getEmployeesSortedByAbsence(int month, int year, boolean descending) {
        List<EmployeeComparison> results = buildMonthlyComparisons(month, year);
        Comparator<EmployeeComparison> comparator = Comparator.comparingDouble(EmployeeComparison::getAbsentHours);
        if (descending) {
            comparator = comparator.reversed();
        }
        results.sort(comparator);
        return results;
    }

    public List<EmployeeComparison> getEmployeesSortedByNetSalary(int month, int year, boolean descending) {
        List<EmployeeComparison> results = buildMonthlyComparisons(month, year);
        Comparator<EmployeeComparison> comparator = Comparator.comparingDouble(EmployeeComparison::getNetSalary);
        if (descending) {
            comparator = comparator.reversed();
        }
        results.sort(comparator);
        return results;
    }

    public List<EmployeeComparison> getEmployeesSortedByAnnualHours(int year, boolean descending) {
        if (year <= 0) {
            throw new IllegalArgumentException("Invalid year");
        }

        double standardAnnualHours = STANDARD_MONTHLY_HOURS * 12.0;
        List<EmployeeComparison> results = new ArrayList<>();

        for (Employee e : employees) {
            double totalHours = 0.0;
            for (WorkRecord r : e.getWorkHistory()) {
                if (r.getYear() == year) {
                    totalHours += r.getHoursWorked();
                }
            }

            double totalNetSalary = 0.0;
            for (Payroll p : e.getPayrollHistory()) {
                if (p.getYear() == year) {
                    totalNetSalary += p.getNetSalary();
                }
            }

            double absentHours = Math.max(0.0, standardAnnualHours - totalHours);
            double absentDays = absentHours / STANDARD_HOURS_PER_DAY;
            double overtimeHours = Math.max(0.0, totalHours - standardAnnualHours);

            results.add(new EmployeeComparison(
                    e, totalHours, absentHours, absentDays, overtimeHours, totalNetSalary
            ));
        }

        Comparator<EmployeeComparison> comparator = Comparator.comparingDouble(EmployeeComparison::getHoursWorked);
        if (descending) {
            comparator = comparator.reversed();
        }
        results.sort(comparator);
        return results;
    }

    public EmployeeComparison getTopWorkingEmployee(int month, int year) {
        List<EmployeeComparison> sorted = getEmployeesSortedByHours(month, year, true);
        return sorted.isEmpty() ? null : sorted.get(0);
    }

    public EmployeeComparison getMostAbsentEmployee(int month, int year) {
        List<EmployeeComparison> sorted = getEmployeesSortedByAbsence(month, year, true);
        return sorted.isEmpty() ? null : sorted.get(0);
    }

    public List<Employee> filterEmployeesByDepartment(String departmentName) {
        List<Employee> filtered = new ArrayList<>();
        if (departmentName == null || departmentName.isBlank()) {
            return filtered;
        }
        String target = departmentName.trim();
        for (Employee e : employees) {
            if (e.getDepartment().getDeptName().equalsIgnoreCase(target)) {
                filtered.add(e);
            }
        }
        return filtered;
    }

    public List<Employee> filterEmployeesByPosition(String positionTitle) {
        List<Employee> filtered = new ArrayList<>();
        if (positionTitle == null || positionTitle.isBlank()) {
            return filtered;
        }
        String target = positionTitle.trim();
        for (Employee e : employees) {
            if (e.getAssignedPosition().getTitle().equalsIgnoreCase(target)) {
                filtered.add(e);
            }
        }
        return filtered;
    }

    public List<Employee> filterRetiredEmployees() {
        List<Employee> filtered = new ArrayList<>();
        for (Employee e : employees) {
            if (e.isRetired()) {
                filtered.add(e);
            }
        }
        return filtered;
    }

    public List<Employee> filterEmployeesByActiveStatus(boolean active) {
        List<Employee> filtered = new ArrayList<>();
        for (Employee e : employees) {
            if (e.isActive() == active) {
                filtered.add(e);
            }
        }
        return filtered;
    }

    public List<Employee> searchEmployeesByName(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllEmployees();
        }
        String target = keyword.trim().toLowerCase();
        List<Employee> filtered = new ArrayList<>();
        for (Employee e : employees) {
            if (e.getName().toLowerCase().contains(target)) {
                filtered.add(e);
            }
        }
        return filtered;
    }

    // ---------------- GUI helpers ----------------

    // Next free 4-digit work record id (>= 1000). Throws if all ids are used.
    public int nextWorkRecordId() {
        int max = 999;
        for (WorkRecord r : workRecords) {
            if (r.getRecordId() > max) {
                max = r.getRecordId();
            }
        }
        if (max < 9999) {
            return max + 1;
        }
        for (int id = 1000; id <= 9999; id++) {
            boolean used = false;
            for (WorkRecord r : workRecords) {
                if (r.getRecordId() == id) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return id;
            }
        }
        throw new IllegalStateException("No free work record id left");
    }

    public int countEmployeesInDepartment(int deptId) {
        int count = 0;
        for (Employee e : employees) {
            if (e.getDepartment() != null && e.getDepartment().getDeptId() == deptId) {
                count++;
            }
        }
        return count;
    }

    public int getDepartmentCount() {
        return departments.size();
    }

    public int getPayrollCount(int month, int year) {
        int count = 0;
        for (Payroll p : payrolls) {
            if (p.getMonth() == month && p.getYear() == year) {
                count++;
            }
        }
        return count;
    }
}