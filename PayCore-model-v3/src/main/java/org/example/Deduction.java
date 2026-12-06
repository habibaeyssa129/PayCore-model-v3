package org.example;
public class Deduction {
    private int deductionId;
    private String type;
    private double amount;
    private String description;

    public Deduction(int deductionId, String type, double amount, String description) {
        if (deductionId <= 0) {
            throw new IllegalArgumentException("Invalid deduction ID");
        }
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Deduction type cannot be empty");
        }

        this.deductionId = deductionId;
        this.type = type;
        setAmount(amount);
        this.description = description;
    }

    public int getDeductionId() { return deductionId; }

    public String getType() { return type; }

    public double getAmount() { return amount; }

    public void setAmount(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Invalid deduction amount");
        }
        this.amount = amount;
    }

    public String getDescription() { return description; }
}