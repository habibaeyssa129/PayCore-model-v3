package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the payroll rules the project relies on.
 * No database is needed: PayrollManager only saves when a FileStorageManager
 * is attached, so these run on their own.
 */
class PayrollManagerTest {

    private PayrollManager manager;
    private Employee sara;

    @BeforeEach
    void setUp() {
        manager = new PayrollManager(new TaxCalculator(), new Bonus());

        Department it = new Department(1, "IT");
        JobPosition managerPosition = new JobPosition(1, "Manager", 40, 500);
        JobPosition hrPosition = new JobPosition(2, "HR", 30, 500);

        manager.registerEmployee("admin_ali", "Admin@1234", "Manager", true,
                1, "Ali Hassan", it, 30, managerPosition);
        sara = manager.registerEmployee("sara", "Sara@1234", "Employee", true,
                2, "Sara Ahmed", it, 25, hrPosition);
    }

    @Test
    @DisplayName("A deduction larger than the salary is rejected, not stored")
    void rejectsDeductionsLargerThanTheSalary() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));

        List<Deduction> deductions = new ArrayList<>();
        deductions.add(new Deduction(1, "Penalty", 20000, "Far too large"));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> manager.processPayroll(2, 11, 2026, deductions));

        assertEquals("Deductions are larger than the gross salary", error.getMessage());
        assertTrue(manager.getAllPayrolls().isEmpty(), "no payroll should have been stored");
    }

    @Test
    @DisplayName("The manager cannot remove the account they are signed in with")
    void managerCannotRemoveTheirOwnAccount() {
        manager.login("admin_ali", "Admin@1234");
        assertTrue(manager.isLoggedIn());

        assertThrows(IllegalStateException.class, () -> manager.removeEmployee(1));
        assertEquals(2, manager.getAllEmployees().size(), "both accounts must still exist");
    }

    @Test
    @DisplayName("The bonus is stored on the payroll and does not move when a rate changes")
    void bonusIsStoredAndDoesNotChangeAfterARateChange() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));

        Payroll payroll = manager.processPayroll(2, 11, 2026);
        assertEquals(660.0, payroll.getBonusAmount(), 0.001,
                "220 hours at 30 per hour is a 10% bonus of 660");

        manager.updateJobPosition(2, 50, 500);

        assertEquals(660.0, payroll.getBonusAmount(), 0.001,
                "the stored bonus must not follow the new hourly rate");
    }

    @Test
    @DisplayName("The payslip names every deduction instead of printing it")
    void payslipShowsEachDeductionByItsType() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));

        List<Deduction> deductions = new ArrayList<>();
        deductions.add(new Deduction(1, "Loan", 300, "Monthly installment"));

        Payroll payroll = manager.processPayroll(2, 11, 2026, deductions);
        String payslip = payroll.generatePayslip();

        assertTrue(payslip.contains("Loan"), "the payslip must name the deduction");
        assertTrue(payslip.contains("300"), "the payslip must show the amount");
        assertTrue(payslip.contains("Net Salary"), "the payslip must end with the net salary");
    }

    @Test
    @DisplayName("A job position used by an old payroll cannot be removed after a promotion")
    void cannotRemoveAJobPositionUsedByAnOldPayroll() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));
        Payroll payroll = manager.processPayroll(2, 11, 2026);
        assertEquals(2, payroll.getJobPosition().getPositionId());

        sara.promoteTo(new JobPosition(3, "Finance", 35, 500));

        assertThrows(IllegalStateException.class, () -> manager.removeJobPosition(2));
        assertEquals(2, manager.getAllJobPositions().size(), "the position must still exist");
    }

    @Test
    @DisplayName("An inactive employee cannot be paid")
    void inactiveEmployeeCannotBePaid() {
        manager.registerEmployee("off", "Off@1234", "Employee", false, 3, "Off",
                sara.getDepartment(), 25, manager.findJobPosition(2));
        manager.addWorkRecord(3, new WorkRecord(2001, 3, 11, 2026, 200));

        assertThrows(IllegalStateException.class, () -> manager.processPayroll(3, 11, 2026));
    }

    @Test
    @DisplayName("Two work records for the same employee and month are refused")
    void refusesADuplicateWorkRecord() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));

        assertThrows(IllegalArgumentException.class,
                () -> manager.addWorkRecord(2, new WorkRecord(1002, 2, 11, 2026, 100)));
    }

    @Test
    @DisplayName("A payroll cannot be processed twice for the same month")
    void refusesToPayTheSameMonthTwice() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));
        manager.processPayroll(2, 11, 2026);

        assertThrows(IllegalStateException.class, () -> manager.processPayroll(2, 11, 2026));
    }

    @Test
    @DisplayName("A removed employee's payroll still counts in the financial report")
    void archivedPayrollStillCountsInTheReport() {
        manager.addWorkRecord(2, new WorkRecord(1001, 2, 11, 2026, 220));
        Payroll payroll = manager.processPayroll(2, 11, 2026);

        ArchivedEmployee removed = new ArchivedEmployee(
                1, 2, "sara", "Sara Ahmed", "Employee", 25, "IT", "HR", null,
                new ArrayList<>(),
                List.of(new ArchivedEmployee.ArchivedPayroll(
                        payroll.getPayrollId(), 11, 2026,
                        payroll.getGrossSalary(), payroll.getTaxAmount(),
                        payroll.getTotalDeductions(), payroll.getNetSalary())));

        FinancialReport report = manager.generateAnnualReport(2026);
        double before = report.getTotalNetSalaries();

        report.addArchivedEmployees(List.of(removed));

        assertEquals(before + payroll.getNetSalary(), report.getTotalNetSalaries(), 0.001,
                "the archived payroll must be added to the report total");
    }
}
