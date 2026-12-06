package org.example;
public class Bonus {
    private double bonusRate;
    private double amountRate;



//    public Bonus(double bonusRate, double amountRate) {
//        if (bonusRate < 0 || amountRate < 0) {
//            throw new IllegalArgumentException("Rates cannot be negative");
//        }
//        if(workRecord.getHoursWorked()>208 && workRecord.getHoursWorked()<224 ){
//        this.bonusRate = bonusRate;
//        this.amountRate = amountRate;}
//    }


    public void calculateBonusRate(double hoursWorked) {
        if (!Double.isFinite(hoursWorked) || hoursWorked < 0) {
            throw new IllegalArgumentException("Invalid working hours");
        }
    if (hoursWorked > 208 && hoursWorked < 224) {
        this.bonusRate = 0.1;
    } else if (hoursWorked >= 224) {
        this.bonusRate = 0.25;
    } else {
        this.bonusRate = 0;
    }
}

    public double calculateAmountRate(double hoursWorked, double hourlyRate) {
        if (!Double.isFinite(hoursWorked) || !Double.isFinite(hourlyRate)
                || hoursWorked < 0 || hourlyRate < 0) {
            throw new IllegalArgumentException("Invalid hours or hourly rate");
        }

        calculateBonusRate(hoursWorked);
        this.amountRate = hoursWorked * hourlyRate * bonusRate;

        return amountRate;
    }



    public double getBonusRate() { return bonusRate; }
    public void setBonusRate(double bonusRate) {
        if (!Double.isFinite(bonusRate) ||
                (bonusRate != 0 && bonusRate != 0.1 && bonusRate != 0.25)) {
            throw new IllegalArgumentException("Invalid bonus rate");
        }
        this.bonusRate = bonusRate;
    }
    public double getAmountRate() { return amountRate; }
//    public void setAmountRate(double amountRate) { this.amountRate = amountRate; }
}