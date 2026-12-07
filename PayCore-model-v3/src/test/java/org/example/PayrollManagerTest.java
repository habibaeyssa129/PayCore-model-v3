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
 * Tests for the payroll rules that the project relies on.
 * No database is needed: PayrollManager only saves when a FileStorageManager
 * is attached, so these run on their own with `mvn test`.
 */
class PayrollManagerTest {

    private PayrollManager manager;
    private Employee boss;
    private Employee sara;

    @BeforeEach
    void setUp() {
        manager = new PayrollManager(new TaxCalculator(), new Bonus());

        Department it = new Department(1, "IT");
        JobPosition managerPosition = new JobPosition(1, "Manager", 40, 500);
        JobPosition hrPosition = new JobPosition(2, "HR", 30, 500);

        boss = manager.registerEmployee("admin_ali", "Admin@1234", "Manager", true,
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
    @DisplayName("A job position that employees hold cannot be removed")
    void cannotRemoveAJobPositionInUse() {
        assertThrows(IllegalStateException.class, () -> manager.removeJobPosition(2));
        assertEquals(2, manager.getAllJobPositions().size(), "the position must still exist");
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
}
