# PayCore Payroll Management System

A Java payroll management system with a JavaFX desktop interface. The interface uses the existing payroll classes and business rules in the project, and the data is stored in a PostgreSQL database.

Run all commands from this folder, the one that contains `pom.xml`.

## Features

- Role-based sign-in for Manager and Employee accounts.
- Manager screens for departments, job positions, employees, work records, payroll, financial reports, and tax summaries.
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

- JDK 21 or newer.
- Maven 3.6 or newer, or the Maven that ships with IntelliJ IDEA.
- PostgreSQL 14 or newer, running on the same machine. Installing it together with pgAdmin is fine.

JavaFX is a normal Maven dependency (JavaFX 21.0.5, `javafx-controls` and `javafx-fxml`). No separate JavaFX SDK install and no `--module-path` configuration is needed. The PostgreSQL driver (`org.postgresql:postgresql`) is also a normal Maven dependency.

## Database setup (do this once)

**1. Create the database**

In pgAdmin: right-click `Databases`, then `Create` > `Database`, and use the name `payroll_db`.

Or in a terminal:

```text
createdb -U postgres payroll_db
```

**2. Create the tables**

In pgAdmin: select `payroll_db`, open `Tools` > `Query Tool`, open the file `db/schema.sql`, and press `F5`.

Or in a terminal:

```text
psql -U postgres -d payroll_db -f db/schema.sql
```

The script is safe to run again. It drops and recreates every table, which is also how you reset the demo data.

**3. Tell the application how to connect**

Open `src/main/resources/db.properties` and set the password you chose when you installed PostgreSQL:

```text
db.url=jdbc:postgresql://localhost:5432/payroll_db
db.user=postgres
db.password=postgres
```

You can leave the file alone and set the environment variables `PAYCORE_DB_URL`, `PAYCORE_DB_USER` and `PAYCORE_DB_PASSWORD` instead. The environment variables win over the file. They are handy when you demo the project on another laptop.

The file holds a password. If the repository is public, keep your real password in the environment variables and leave a placeholder in the file.

## How to run

1. Build the project:

   ```text
   mvn clean package
   ```

2. Create the sample data and the Manager account. This only has to be done once, while the database is empty:

   ```text
   mvn exec:java -Dexec.mainClass=org.example.Main
   ```

3. Start the graphical application:

   ```text
   mvn javafx:run
   ```

The application entry point is `org.example.ui.MainApp`. Run it through Maven (`mvn javafx:run`) or from the IDE. The generated jar is not an executable jar, so `java -jar` is not the way to start the app.

## Run in IntelliJ IDEA

1. Open the project folder. If IntelliJ opens it as a plain Java project, right-click `pom.xml` and choose **Add as Maven Project**, then wait for the Maven sync to finish.
2. Set the project SDK to JDK 21 or newer in **File > Project Structure > Project**.
3. Run `org.example.Main` once (green arrow) to create the sample data, then run `org.example.ui.MainApp`. Both get the full classpath, so the database driver is included.
4. To look at the tables inside IntelliJ, open the **Database** tool window, add a data source for PostgreSQL, and point it at `payroll_db`.

## Sample accounts

| Username | Password | Role | Note |
| --- | --- | --- | --- |
| `admin_ali` | `Admin@1234` | Manager | Full access |

`Main` creates the manager account only when the database is empty. Employee accounts are created by the manager from the Employees screen.

## Where the data lives

The database `payroll_db` holds these tables:

- `departments`, `positions`, `employees`, `work_records`, `payrolls`, `deductions` for the live data.
- `archived_employees`, `archived_work_records`, `archived_payrolls` for the history of removed employees.

Passwords are stored as SHA-256 hashes, never as plain text.

If the database is not reachable, the application does not open a broken window. It shows a message with the URL it tried, the reason the connection failed, and a short checklist.

## Resetting the demo data

Run `db/schema.sql` again, then run `Main` once. The tables are recreated empty and the manager account comes back.
