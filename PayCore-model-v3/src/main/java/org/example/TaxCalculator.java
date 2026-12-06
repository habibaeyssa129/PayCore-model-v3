package org.example;
public class TaxCalculator {
    private double taxRate;
    private double taxAmount;

//    public TaxCalculator(double taxRate) {
//        setTaxRate(taxRate);
//    }

    public double getTaxRate() { return taxRate; }
    public void setTaxRate(String titleJob) {
        if (titleJob == null || titleJob.isBlank()) {
            throw new IllegalArgumentException("Job title cannot be empty");
        }
        if (titleJob.equalsIgnoreCase("Manager")) {
            this.taxRate = 0.05;
        } else if (titleJob.equalsIgnoreCase("Employee")) {
            this.taxRate = 0.1;
        } else {
            throw new IllegalArgumentException("Unsupported job title");
        }
    }


    public double calculateTax(double taxableSalary) {
        if (!Double.isFinite(taxableSalary) || taxableSalary < 0) {
            throw new IllegalArgumentException("Invalid taxable salary");
        }
        if (taxRate <= 0) {
            throw new IllegalStateException("Tax rate has not been set");
        }
        this.taxAmount = taxableSalary * taxRate;
        return taxAmount;
    }
    public double getTaxAmount() {
        return taxAmount;
    }
}