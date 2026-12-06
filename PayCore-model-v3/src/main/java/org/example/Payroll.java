package org.example;

import java.util.ArrayList;
import java.util.List;

public class Payroll {

    private int payrollId;
    private Employee employee;
    private WorkRecord workRecord;
    private List<Deduction> deductions;
    private double grossSalary;
    private double taxAmount;
    private double totalDeductions;
    private double netSalary;
    private int month;
    private int year;
    private TaxCalculator taxCalculator;
    private Bonus bonus;
    private JobPosition jp;

    public Payroll(int payrollId,
                   Employee employee,
                   WorkRecord workRecord,
                   TaxCalculator taxCalculator,
                   Bonus bonus,
                   JobPosition jp) {

        if (payrollId <= 0) {
            throw new IllegalArgumentException("Invalid payroll ID");
        }
        if (employee == null || workRecord == null ||
                taxCalculator == null || jp == null) {
            throw new IllegalArgumentException("Required data cannot be Empty");
        }
        if (workRecord.getEmployeeId() != employee.getEmployeeId()) {
            throw new IllegalArgumentException("Work record does not belong to this employee");
        }
        if (employee.getAssignedPosition() == null
                || employee.getAssignedPosition().getPositionId() != jp.getPositionId()) {
            throw new IllegalArgumentException(
                    "Job position does not match employee"
            );
        }
        this.payrollId = payrollId;
        this.employee = employee;
        this.workRecord = workRecord;
        this.taxCalculator = taxCalculator;
        this.bonus = bonus;
        this.jp = jp;

        this.month = workRecord.getMonth();
        this.year = workRecord.getYear();

        this.deductions = new ArrayList<>();
    }

    // Reconstruction constructor for loading historical payroll records from storage
    public Payroll(int payrollId,
                   Employee employee,
                   WorkRecord workRecord,
                   TaxCalculator taxCalculator,
                   Bonus bonus,
                   JobPosition jp,
                   double grossSalary,
                   double taxAmount,
                   double totalDeductions,
                   double netSalary,
                   List<Deduction> savedDeductions) {

        if (payrollId <= 0) {
            throw new IllegalArgumentException("Invalid payroll ID");
        }
        if (employee == null || workRecord == null ||
                taxCalculator == null || jp == null) {
            throw new IllegalArgumentException("Required data cannot be Empty");
        }
        if (workRecord.getEmployeeId() != employee.getEmployeeId()) {
            throw new IllegalArgumentException("Work record does not belong to this employee");
        }

        this.payrollId = payrollId;
        this.employee = employee;
        this.workRecord = workRecord;
        this.taxCalculator = taxCalculator;
        this.bonus = bonus;
        this.jp = jp;

        this.month = workRecord.getMonth();
        this.year = workRecord.getYear();

        this.grossSalary = grossSalary;
        this.taxAmount = taxAmount;
        this.totalDeductions = totalDeductions;
        this.netSalary = netSalary;
        this.deductions = (savedDeductions != null) ? new ArrayList<>(savedDeductions) : new ArrayList<>();
    }

    public void addDeduction(Deduction deduction) {
        if (deduction == null) {
            throw new IllegalArgumentException(
                    "Deduction cannot be null"
            );
        }
        deductions.add(deduction);
    }

    public double calculateGrossSalary() {

        double salary = jp.getBaseSalary()
                + (workRecord.getHoursWorked()
                * jp.getHourlyRate())
                + jp.getAllowances();

        if (bonus != null) {
            salary += bonus.calculateAmountRate(
                    workRecord.getHoursWorked(),
                    jp.getHourlyRate()
            );
        }

        grossSalary = salary;
        return grossSalary;
    }

    public double calculateTax() {
        calculateGrossSalary();
        taxCalculator.setTaxRate(jp.getTitle());
        taxAmount = taxCalculator.calculateTax(grossSalary);
        return taxAmount;
    }

    public double calculateTotalDeductions() {

        double total = 0;

        for (Deduction d : deductions) {
            total += d.getAmount();
        }

        totalDeductions = total;

        return totalDeductions;
    }

    public double calculateNetSalary() {
        calculateTax();
        calculateTotalDeductions();

        netSalary = grossSalary - taxAmount - totalDeductions;

        return netSalary;
    }

    public String generatePayslip() {

        StringBuilder sb = new StringBuilder();

        sb.append("========== PAYSLIP ==========\n");
        sb.append("Payroll ID : ").append(payrollId).append("\n");
        sb.append("Employee : ").append(employee.getName()).append("\n");
        sb.append("Period : ").append(month)
                .append("/").append(year).append("\n");

        sb.append("-----------------------------\n");

        sb.append(String.format(
                "Gross Salary : %.2f%n", grossSalary
        ));

        sb.append(String.format(
                "Tax :: %.2f%n ", taxAmount
        ));

        for (Deduction d : deductions) {
            System.out.println(" " + d.getType() + d.getAmount());
        }

        sb.append(String.format(
                "Total Deductions:%.2f%n ",
                totalDeductions
        ));

        System.out.println("--------------------------");
        sb.append(String.format(
                "Net Salary : %.2f%n ", netSalary
        ));

        System.out.println("--------------------------");

        return sb.toString();
    }

    public int getPayrollId() { return payrollId; }
    public Employee getEmployee() { return employee; }
    public WorkRecord getWorkRecord() { return workRecord; }
    public List<Deduction> getDeductions() {
        return new ArrayList<>(deductions);
    }
    public int getMonth() { return month; }
    public int getYear() { return year; }

    public JobPosition getJobPosition() {
        return jp;
    }

    public double getBonusAmount() {
        return bonus == null ? 0.0 : bonus.calculateAmountRate(workRecord.getHoursWorked(), jp.getHourlyRate());
    }
    public double getGrossSalary() { return grossSalary; }
    public double getTaxAmount() { return taxAmount; }
    public double getTotalDeductions() { return totalDeductions; }
    public double getNetSalary() { return netSalary; }

    public String getEmployeeName() {
        return employee == null ? null : employee.getName();
    }
}

