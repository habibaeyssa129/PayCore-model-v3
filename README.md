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
- PostgreSQL persistence through JDBC: every change is saved in the database, so the data survives a restart. Run the application on one machine at a time: it keeps the payroll in memory and writes it back after every change, so two copies open at once would overwrite each other.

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

The project is built and tested on PostgreSQL. To use another database such as MySQL, two things must change: the JDBC driver in `pom.xml` and the URL in `db.properties`, and the PostgreSQL-specific parts of `db/schema.sql` (the password-hash check that uses the `~` operator, and the unique index on `lower(username)`).
The application is written against it: the driver in `pom.xml` and the URL in `src/main/resources/db.properties`. MySQL and SQL Server are not supported, though `db/schema.sql` is plain SQL and easy to adapt.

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

Open `src/main/resources/db.properties`. It ships with:

```text
db.url=jdbc:postgresql://localhost:5432/payroll_db
db.user=postgres
db.password=postgres
```

Change `db.password` to the password you chose when you installed PostgreSQL. If your server is not on the default port, change the port in `db.url` too. The database name must stay `payroll_db`, because that is the name `db/schema.sql` and this README use.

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

   You should see `Login Check [SUCCESS]` at the end. If you do not, the application cannot reach the database, and the message above it says why.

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

`Main` creates the manager account only when the database is empty. Employee accounts are created by the manager from the Employees screen, using **Employees > Register employee**.
## Where the data lives

The database `payroll_db` holds these tables:

- `departments`, `positions`, `employees`, `work_records`, `payrolls`, `deductions` for the live data.
- `archived_employees`, `archived_work_records`, `archived_payrolls` for the history of removed employees.

Passwords are stored as SHA-256 hashes, never as plain text.

If the database is not reachable, the application does not open a broken window. It shows a message with the URL it tried, the reason the connection failed, and a short checklist.

## Resetting the demo data

Run `db/schema.sql` again, then run `Main` once. The tables are recreated empty and the manager account comes back.

## Troubleshooting

| What you see | What it means | Fix |
| --- | --- | --- |
| `no POM in this directory` | You are in the repository root, not the project folder. | `cd PayCore-model-v3` |
| `FATAL: database "payroll_db" does not exist` | The database was never created. | Run step 1 of Database setup. |
| `FATAL: password authentication failed for user "postgres"` | The password in `db.properties` is not your PostgreSQL password. | Fix `db.password`, or set `PAYCORE_DB_PASSWORD`. |
| `Connection to localhost:5432 refused` | PostgreSQL is not running, or it listens on another port. | Start the PostgreSQL service, or fix the port in `db.url`. |
| `relation "employees" does not exist` | The tables were never created, or you ran `schema.sql` against a different database. | Run step 2 of Database setup against `payroll_db`. |
| `column "bonus" does not exist` | The database was created with an older copy of `db/schema.sql`, or `schema.sql` was run from a different copy of the project. | Run `db/schema.sql` from this project's `db` folder again, then run `Main` once. |
| The login screen opens but `admin_ali` is rejected | The sample data was never created. | Run `mvn exec:java -Dexec.mainClass=org.example.Main`. |
| `WARNING: Loading FXML document with JavaFX API of version 27 by JavaFX runtime of version 21.0.5` | Harmless version note from JavaFX. The application works normally. | Nothing to do. |
