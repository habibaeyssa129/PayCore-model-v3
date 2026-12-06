# PayCore Payroll Management System

A Java payroll management system with a JavaFX desktop interface. The interface uses the existing payroll classes and business rules in the project.


The project is in the PayCore-model-v3/ folder. Run all commands from inside it.

## Features

- Role-based sign-in for Manager and Employee accounts.
- Manager screens for departments, job positions, employees, work records, payroll, financial reports, and tax summaries.
- Employee screens for their own profile, work records, and payslips.
- Payroll calculations and validation handled by the existing `PayrollManager`, `Payroll`, `Bonus`, and `TaxCalculator` classes.
- Local text-file persistence in the `data/` directory.

## Project layout

- `pom.xml` Maven build file.
- `src/main/java/org/example/` payroll domain classes, business logic, and console entry point (`Main`).
- `src/main/java/org/example/ui/` JavaFX application and UI controllers.
- `src/main/resources/auth/` login FXML.
- `src/main/resources/manager/` dashboard FXML.
- `src/main/resources/css/` application styles.
- `data/` local runtime data files. This directory is created on first run and is excluded from Git.

## Requirements

- JDK 21 or newer.
- Maven 3.6 or newer, or the Maven that ships with IntelliJ IDEA.

JavaFX is a normal Maven dependency (JavaFX 21.0.5, `javafx-controls` and `javafx-fxml`). No separate JavaFX SDK install and no `--module-path` configuration is needed.

## How to run

1. Build the project:

   ```text
   mvn clean package
   ```

2. Create the initial local data and the Manager account. This only has to be done once on a fresh copy, while `data/` is empty:

   ```text
   java -cp target/classes org.example.Main
   ```

3. Start the graphical application:

   ```text
   mvn javafx:run
   ```

The application entry point is `org.example.ui.MainApp`. Run it through Maven (`mvn javafx:run`) or from the IDE. The generated jar is not an executable jar, so `java -jar` is not the way to start the app.

## Run in IntelliJ IDEA

1. Open the project folder. If IntelliJ opens it as a plain Java project, right-click `pom.xml` and choose **Add as Maven Project**, then wait for the Maven sync to finish.
2. Set the project SDK to JDK 21 or newer in **File > Project Structure > Project**.
3. Run it from the Maven tool window: **PayCore-model-v3 > Plugins > javafx > javafx:run**. Running `org.example.ui.MainApp` directly from the IDE also works.

## Local data and sample accounts

`Main` creates initial sample departments, positions, employee accounts, work records, and payrolls when the local data store is empty. The JavaFX application reads and updates that same local `data/` directory. Each team member gets a separate local data store; runtime data is not shared through Git. Delete the `data/` folder to reset the application.

Use the sample credentials defined in `src/main/java/org/example/Main.java` for local testing. The sample data includes an inactive employee account that cannot sign in.
