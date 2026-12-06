package org.example;

public class EmployeeComparison {
    private final Employee employee;
    private final double hoursWorked;
    private final double absentHours;
    private final double absentDays;
    private final double overtimeHours;
    private final double netSalary;

    public EmployeeComparison(Employee employee, double hoursWorked, double absentHours,
                              double absentDays, double overtimeHours, double netSalary) {
        this.employee = employee;
        this.hoursWorked = hoursWorked;
        this.absentHours = absentHours;
        this.absentDays = absentDays;
        this.overtimeHours = overtimeHours;
        this.netSalary = netSalary;
    }

    public Employee getEmployee() {
        return employee;
    }

    public int getEmployeeId() {
        return employee.getEmployeeId();
    }

    public String getEmployeeName() {
        return employee.getName();
    }

    public String getDepartmentName() {
        return employee.getDepartment().getDeptName();
    }

    public String getPositionTitle() {
        return employee.getAssignedPosition().getTitle();
    }

    public double getHoursWorked() {
        return hoursWorked;
    }

    public double getAbsentHours() {
        return absentHours;
    }

    public double getAbsentDays() {
        return absentDays;
    }

    public double getOvertimeHours() {
        return overtimeHours;
    }

    public double getNetSalary() {
        return netSalary;
    }

    @Override
    public String toString() {
        return String.format(
                "ID: %d | %s (%s - %s) | Hours: %.1f | Absent: %.1f hrs (%.1f days) | Overtime: %.1f hrs | Net Salary: %.2f",
                getEmployeeId(), getEmployeeName(), getDepartmentName(), getPositionTitle(),
                hoursWorked, absentHours, absentDays, overtimeHours, netSalary
        );
    }
}