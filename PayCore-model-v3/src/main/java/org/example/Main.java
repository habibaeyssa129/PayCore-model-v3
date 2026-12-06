package org.example;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== Payroll Management System - File System DB Test (v2.0) ===\n");

        TaxCalculator taxCalculator = new TaxCalculator();
        Bonus bonus = new Bonus();
        PayrollManager manager = new PayrollManager(taxCalculator, bonus);

        // Enable File System Database in "data" folder
        manager.enablePersistence("data");

        if (manager.getAllEmployees().isEmpty()) {
            System.out.println("No existing data found. Seeding initial database...");

            Department itDept = manager.createDepartment(101, "IT");
            Department hrDept = manager.createDepartment(102, "HR");

            JobPosition managerPos = manager.createJobPosition(1, "Manager", 50.0, 1500.0);
            JobPosition empPos = manager.createJobPosition(2, "Employee", 25.0, 500.0);
            JobPosition seniorEmpPos = manager.createJobPosition(3, "Employee", 35.0, 800.0);

            manager.registerEmployee(
                    "admin_ali", "Admin@1234", "Manager", true,
                    1, "Ali Hassan", itDept, 45, managerPos
            );
            Employee sara = manager.registerEmployee(
                    "sara_m", "Sara#2026", "Employee", true,
                    2, "Sara Mohamed", itDept, 61, empPos
            );
            manager.registerEmployee(
                    "omar_k", "Omar$9876", "Employee", false,
                    3, "Omar Khaled", hrDept, 28, empPos
            );

            // Promote Sara after registration (tests historical vs current position)
            sara.promoteTo(seniorEmpPos);
            manager.updateEmployee(sara);

            manager.addWorkRecord(1, new WorkRecord(1001, 1, 11, 2026, 176.0));
            manager.addWorkRecord(2, new WorkRecord(1002, 2, 11, 2026, 160.0));
            manager.addWorkRecord(3, new WorkRecord(1003, 3, 11, 2026, 120.0));

            Deduction lateDeduction = new Deduction(1, "Attendance", 200.0, "Late arrivals");
            manager.processPayroll(1, 11, 2026);
            manager.processPayroll(2, 11, 2026);
            manager.processPayroll(3, 11, 2026, List.of(lateDeduction));

            System.out.println("Initial data saved to 'data/' directory!\n");
        } else {
            System.out.println("Loaded existing database from 'data/' directory!");
            System.out.println("Departments: " + manager.getAllDepartments().size()
                    + " | Positions: " + manager.getAllJobPositions().size()
                    + " | Employees: " + manager.getAllEmployees().size()
                    + " | WorkRecords: " + manager.getAllWorkRecords().size()
                    + " | Payrolls: " + manager.getAllPayrolls().size() + "\n");
        }

        // Verify login works with restored SHA-256 password hash
        LoginResult loginResult = manager.login("admin_ali", "Admin@1234");
        System.out.println("Login Check [" + loginResult.getStatus() + "]: " + loginResult.getMessage());

        // Verify restored comparisons & payrolls
        System.out.println("\n--- Restored Manager Comparisons (Nov 2026) ---");
        for (EmployeeComparison c : manager.getEmployeesSortedByHours(11, 2026, true)) {
            System.out.println("  " + c);
        }

        System.out.println("\n--- Restored Monthly Report (Nov 2026) ---");
        System.out.println(manager.generateMonthlyReport(11, 2026).generateReport());
    }
}