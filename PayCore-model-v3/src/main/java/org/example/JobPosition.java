package org.example;

public class JobPosition {
    private int positionId;
    private String title;
    private static final double BASE_SALARY = 5000;
    private double hourlyRate;
    private double allowances;

    public JobPosition(int positionId, String title, double hourlyRate, double allowances) {
        setPositionId(positionId);
        setTitle(title);
        setHourlyRate(hourlyRate);
        setAllowances(allowances);
    }

    // Getters
    public int getPositionId() { return positionId; }
    public String getTitle() { return title; }
    public double getBaseSalary() { return BASE_SALARY; }
    public double getHourlyRate() { return hourlyRate; }
    public double getAllowances() { return allowances; }

    // Setters
    public void setHourlyRate(double hourlyRate) {
        if (hourlyRate < 0) {
            throw new IllegalArgumentException("Hourly rate cannot be negative");
        }
        this.hourlyRate = hourlyRate;
    }
    private void setPositionId(int positionId) {
        if (positionId <= 0) {
            throw new IllegalArgumentException("Invalid position ID");
        }
        this.positionId = positionId;
    }

    private void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be empty");
        }
        String t = title.trim();
        if (!t.equalsIgnoreCase("Manager") && !t.equalsIgnoreCase("Employee")) {
            throw new IllegalArgumentException("Title must be Manager or Employee");
        }
        this.title = t;
    }
    public void setAllowances(double allowances) {
        if (!Double.isFinite(allowances) || allowances < 0) {
            throw new IllegalArgumentException("Invalid allowances");
        }
        this.allowances = allowances;
    }
}