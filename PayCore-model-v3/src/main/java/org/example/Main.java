package org.example;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== Payroll Management System - PostgreSQL Database Test ===\n");

        TaxCalculator taxCalculator = new TaxCalculator();
        Bonus bonus = new Bonus();
        PayrollManager manager = new PayrollManager(taxCalculator, bonus);

        // Connect to the PostgreSQL database
        manager.enablePersistence("data");

        boolean emptyDatabase = manager.getAllEmployees().isEmpty()
                && manager.getAllDepartments().isEmpty()
                && manager.getAllJobPositions().isEmpty();

        if (emptyDatabase) {
            System.out.println("No existing data found. Seeding initial database...");

            // Departments the manager picks from when registering employees.
            Department itDept = manager.createDepartment(101, "IT");
            manager.createDepartment(102, "HR");

            // Job positions the manager picks from when registering employees.
            JobPosition managerPos = manager.createJobPosition(1, "Manager", 50.0, 1500.0);
            manager.createJobPosition(2, "Employee", 25.0, 500.0);
            manager.createJobPosition(3, "Employee", 35.0, 800.0);

            // Only the manager account is created here.
            // The manager registers the employees from inside the application.
            manager.registerEmployee(
                    "admin_ali", "Admin@1234", "Manager", true,
                    1, "Ali Hassan", itDept, 45, managerPos
            );

            System.out.println("Initial data saved to the PostgreSQL database!\n");
        } else {
            System.out.println("Loaded existing data from the PostgreSQL database!");
        }

        System.out.println("Departments: " + manager.getAllDepartments().size()
                + " | Positions: " + manager.getAllJobPositions().size()
                + " | Employees: " + manager.getAllEmployees().size()
                + " | WorkRecords: " + manager.getAllWorkRecords().size()
                + " | Payrolls: " + manager.getAllPayrolls().size() + "\n");

        // Verify login works with the restored SHA-256 password hash
        LoginResult loginResult = manager.login("admin_ali", "Admin@1234");
        System.out.println("Login Check [" + loginResult.getStatus() + "]: " + loginResult.getMessage());
    }
}