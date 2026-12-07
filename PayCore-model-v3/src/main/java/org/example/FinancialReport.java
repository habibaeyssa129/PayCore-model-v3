package org.example;

import java.util.ArrayList;
import java.util.List;

public class FinancialReport implements ReportGenerator {

    private int reportId;
    private String reportType;
    private int month;
    private int year;

    private double totalGrossSalaries;
    private double totalTaxes;
    private double totalDeductions;
    private double totalNetSalaries;
    private List<Payroll> payrolls;
    private List<ArchivedEmployee.ArchivedPayroll> archivedPayrolls = new ArrayList<>();

    public FinancialReport(List<Payroll> payrolls, int reportId,
                           String reportType, int month, int year) {

        if (payrolls == null) {
            throw new IllegalArgumentException("Payroll list cannot be Empty");
        }

        if (reportId <= 0) {
            throw new IllegalArgumentException("Invalid report ID");
        }

        if (reportType == null ||
                (!reportType.equalsIgnoreCase("Monthly")
                        && !reportType.equalsIgnoreCase("Annual"))) {
            throw new IllegalArgumentException("Invalid report type");
        }

        if (year <= 0) {
            throw new IllegalArgumentException("Invalid year");
        }

        String normalizedType = reportType.trim();
        if (normalizedType.equalsIgnoreCase("Monthly")) {
            if (month < 1 || month > 12) {
                throw new IllegalArgumentException("Month must be between 1 and 12");
            }
        } else {
            month = 0;
        }

        this.payrolls = new ArrayList<>(payrolls);
        this.reportId = reportId;
        this.reportType = normalizedType;
        this.month = month;
        this.year = year;

        calculateTotalPayroll();
    }

    public double calculateTotalPayroll() {
        totalGrossSalaries = 0;
        totalTaxes = 0;
        totalDeductions = 0;
        totalNetSalaries = 0;

        for (Payroll payroll : payrolls) {
            if (payroll.getYear() == year) {
                if (reportType.equalsIgnoreCase("Annual")
                        || payroll.getMonth() == month) {
                    totalGrossSalaries += payroll.getGrossSalary();
                    totalTaxes += payroll.getTaxAmount();
                    totalDeductions += payroll.getTotalDeductions();
                    totalNetSalaries += payroll.getNetSalary();
                }
            }
        }

        // Payrolls kept for employees who were removed still count: the money
        // was paid, so deleting the employee must not change an old report.
        for (ArchivedEmployee.ArchivedPayroll payroll : archivedPayrolls) {
            if (payroll.year() == year) {
                if (reportType.equalsIgnoreCase("Annual")
                        || payroll.month() == month) {
                    totalGrossSalaries += payroll.gross();
                    totalTaxes += payroll.tax();
                    totalDeductions += payroll.totalDeductions();
                    totalNetSalaries += payroll.net();
                }
            }
        }

        return totalNetSalaries;
    }

    /**
     * Adds the payrolls kept for removed employees, so a report generated after
     * an employee was removed still counts the salaries that were paid to them.
     */
    public void addArchivedEmployees(List<ArchivedEmployee> archived) {
        if (archived == null) {
            return;
        }
        for (ArchivedEmployee employee : archived) {
            if (employee.payrolls() != null) {
                archivedPayrolls.addAll(employee.payrolls());
            }
        }
        calculateTotalPayroll();
    }

    public String generateMonthlyReport() {
        reportType = "Monthly";
        calculateTotalPayroll();
        return "===== Monthly Financial Report ====="
                + "\n Report ID: " + reportId
                + "\n Month: " + month
                + "\n Year: " + year
                + "\n Total Gross Salaries: " + totalGrossSalaries
                + "\n Total Taxes: " + totalTaxes
                + "\n Total Deductions: " + totalDeductions
                + "\n Total Net Salaries: " + totalNetSalaries;
    }

    public String generateAnnualReport() {
        reportType = "Annual";
        month = 0;
        calculateTotalPayroll();

        return "===== Annual Financial Report ====="
                + "\n Report ID: " + reportId
                + "\n Year: " + year
                + "\n Total Gross Salaries: " + totalGrossSalaries
                + "\n Total Taxes: " + totalTaxes
                + "\n Total Deductions: " + totalDeductions
                + "\n Total Net Salaries: " + totalNetSalaries;
    }

    @Override
    public String generateReport() {
        if (reportType.equalsIgnoreCase("Monthly")) {
            return generateMonthlyReport();
        } else if (reportType.equalsIgnoreCase("Annual")) {
            return generateAnnualReport();
        } else {
            throw new IllegalArgumentException("Invalid report type");
        }
    }

    // Getters
    public int getReportId() { return reportId; }
    public String getReportType() { return reportType; }
    public int getMonth() { return month; }
    public int getYear() { return year; }

    public double getTotalGrossSalaries() {
        calculateTotalPayroll();
        return totalGrossSalaries;
    }

    public double getTotalTaxes() {
        calculateTotalPayroll();
        return totalTaxes;
    }

    public double getTotalDeductions() {
        calculateTotalPayroll();
        return totalDeductions;
    }

    public double getTotalNetSalaries() {
        calculateTotalPayroll();
        return totalNetSalaries;
    }
}