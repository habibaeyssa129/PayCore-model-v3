# PayCore Payroll Management System

A Java payroll management system with a JavaFX desktop interface. The interface uses the existing payroll classes and business rules in the project, and the data is stored in a PostgreSQL database.

## Start here

After cloning, the Maven project is in the **`PayCore-model-v3`** subfolder. Every command below runs from that folder, the one that contains `pom.xml`:

```text
cd PayCore-model-v3
```

If you get `The goal you specified requires a project to execute but there is no POM in this directory`, you are one folder too high. Run the `cd` above and try again.

## Quick start

For anyone who just wants it running, in order:

```text
cd PayCore-model-v3
createdb -U postgres payroll_db
psql -U postgres -d payroll_db -f db/schema.sql
mvn clean package
mvn exec:java -Dexec.mainClass=org.example.Main
mvn javafx:run
```

Then sign in with **`admin_ali` / `Admin@1234`**.

Two of those steps are easy to skip and both of them stop the application:

- `createdb` makes the database. Without it you get `FATAL: database "payroll_db" does not exist`.
- `mvn exec:java -Dexec.mainClass=org.example.Main` creates the sample data and the Manager account. Without it the login screen opens but there is no account to sign in with.

If your PostgreSQL password is not `postgres`, set it before running anything: see **Database setup**, step 3.

## Features

- Role-based sign-in for Manager and Employee accounts.
- Manager screens for departments, job positions, employees, work records, payroll, financial reports, tax summaries, and an archive of removed employees.
- Employee screens for their own profile, work records, and payslips.
- Payroll calculations and validation handled by the existing `PayrollManager`, `Payroll`, `Bonus`, and `TaxCalculator` classes.
- PostgreSQL persistence through JDBC: every change is saved in the database, so the data survives a restart and can be shared by pointing every machine at the same server.

## Project layout

- `pom.xml` Maven build file.
- `db/schema.sql` the SQL script that creates all the tables.
- `src/main/java/org/example/` payroll domain classes, business logic, and console entry point (`Main`).
- `src/main/java/org/example/db/` the database layer: connection settings, connection factory, and one DAO class per table.
- `src/main/java/org/example/ui/` JavaFX application and UI controllers.
- `src/main/resources/db.properties` database URL, user and password.
- `src/main/resources/auth/` login FXML.
- `src/main/resources/manager/` dashboard FXML.
- `src/main/resources/css/` application styles.

## Requirements

- JDK 21 or newer. Check with `java -version`.
- Maven 3.6 or newer, or the Maven that ships with IntelliJ IDEA.
- PostgreSQL 14 or newer, running on the same machine. Installing it together with pgAdmin is fine.

JavaFX is a normal Maven dependency (JavaFX 21.0.5, `javafx-controls` and `javafx-fxml`). No separate JavaFX SDK install and no `--module-path` configuration is needed. The PostgreSQL driver (`org.postgresql:postgresql`) is also a normal Maven dependency.
