package org.example;

public class TaxSummary implements ReportGenerator {
    private Employee employee;
    private int year;
    private double totalGrossIncome;
    private double totalTaxPaid;

    public TaxSummary(Employee employee, int year) {
        setEmployee(employee);
        setYear(year);
        this.totalGrossIncome = calculateTotalIncome();
        this.totalTaxPaid = calculateTotalTax();
    }

    public Employee getEmployee() { return employee; }
    public int getYear() { return year; }

    public double getTotalGrossIncome() {
        this.totalGrossIncome = calculateTotalIncome();
        return totalGrossIncome;
    }

    public double getTotalTaxPaid() {
        this.totalTaxPaid = calculateTotalTax();
        return totalTaxPaid;
    }

    public void setEmployee(Employee employee) {
        if (employee == null) throw new EmployeeNotFoundException("Employee not found");
        this.employee = employee;
    }

    public void setYear(int year) {
        if (year <= 0) throw new IllegalArgumentException("Year must be greater than zero");
        this.year = year;
    }

    public double calculateTotalIncome() {
        double total = 0;
        for (Payroll payroll : employee.getPayrollHistory()) {
            if (payroll.getYear() == year) {
                total += payroll.getGrossSalary();
            }
        }
        this.totalGrossIncome = total;
        return total;
    }

    public double calculateTotalTax() {
        double totalTax = 0;
        for (Payroll payroll : employee.getPayrollHistory()) {
            if (payroll.getYear() == year) {
                totalTax += payroll.getTaxAmount();
            }
        }
        this.totalTaxPaid = totalTax;
        return totalTax;
    }

    @Override
    public String generateReport() {
        totalGrossIncome = calculateTotalIncome();
        totalTaxPaid = calculateTotalTax();
        return "=====TaxSummary====="
                + " Employee: " + employee.getName()
                + "\n year: " + year
                + "\n totalGrossIncome: " + totalGrossIncome
                + "\n totalTaxPaid: " + totalTaxPaid;
    }
}