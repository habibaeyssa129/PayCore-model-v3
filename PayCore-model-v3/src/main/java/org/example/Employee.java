package org.example;

import java.util.ArrayList;
import java.util.List;

public class Employee extends User {
    private int employeeId;
    private Department department;
    private String name;
    private int age;
    private static final int RETIREMENT_AGE = 60;
    // Association
    private JobPosition assignedPosition;
    // Temp
    private List<WorkRecord> workHistory;
    private List<Payroll> payrollHistory;

    public Employee(String username, String password, String role, boolean isActive,
                    int employeeId, String name, Department department, int age, JobPosition assignedPosition) {
        super(username, password, role, isActive);

        if (employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee ID");
        }
        if (assignedPosition == null) {
            throw new IllegalArgumentException("Job position Cannot be Empty");
        }

        this.employeeId = employeeId;
        setDepartment(department);
        setName(name);
        setAge(age);
        this.assignedPosition = assignedPosition;
        this.workHistory = new ArrayList<>();
        this.payrollHistory = new ArrayList<>();
    }

    public boolean isRetired() {
        return this.age >= RETIREMENT_AGE;
    }

    public void promoteTo(JobPosition newPosition) {
        if (newPosition == null) {
            throw new IllegalArgumentException("Job position cannot be Empty");
        }
        this.assignedPosition = newPosition;
    }

    // Getters and Setters
    public int getEmployeeId() { return employeeId; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public JobPosition getAssignedPosition() { return assignedPosition; }
    public List<WorkRecord> getWorkHistory() {
        return new ArrayList<>(workHistory);
    }
    public List<Payroll> getPayrollHistory() {
        return new ArrayList<>(payrollHistory);
    }
    public void addPayroll(Payroll payroll) {
        if (payroll == null) {
            throw new IllegalArgumentException("payroll Cannot be Empty");
        }
        payrollHistory.add(payroll);
    }
    public Department getDepartment() {
        return department;
    }

    public void setAge(int age) {
        if (age < 18 || age > 70) {
            throw new IllegalArgumentException("Age must be between 18 and 70");
        }
        this.age = age;
    }

    public void setDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("Department Cannot be Empty");
        }
        this.department = department;
    }

    public void addWorkRecord(WorkRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Work record Cannot be Empty");
        }
        workHistory.add(record);
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name Cannot be Empty");
        }
        this.name = name.trim();
    }
}