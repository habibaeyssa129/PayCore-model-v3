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

            // Only the manager account is created here.
            // Departments, job positions and employees are all added from inside the application.
            Department itDept = new Department(101, "IT");
            JobPosition managerPos = new JobPosition(1, "Manager", 50.0, 1500.0);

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