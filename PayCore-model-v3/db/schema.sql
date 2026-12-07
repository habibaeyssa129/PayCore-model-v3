-- ============================================================
--  PayCore payroll database (PostgreSQL)
--
--  Run once, from the project folder:
--      psql -U postgres -d payroll_db -f db/schema.sql
--
--  The script is safe to re-run: it drops and recreates every
--  table, so it also works as a "reset the demo data" command.
--
--  Table names and column names follow the classes in
--  src/main/java/org/example:
--      Department   -> departments
--      JobPosition  -> positions
--      Employee     -> employees
--      WorkRecord   -> work_records
--      Payroll      -> payrolls
--      Deduction    -> deductions
--  The archive_* tables keep removed employees, the same way the
--  old data/archive_employees.txt file did.
-- ============================================================

-- Keeps the output quiet on a brand new database (the DROP ... IF EXISTS
-- statements print a notice for every table that does not exist yet).
SET client_min_messages = warning;

BEGIN;

DROP TABLE IF EXISTS deductions CASCADE;
DROP TABLE IF EXISTS archived_payrolls CASCADE;
DROP TABLE IF EXISTS archived_work_records CASCADE;
DROP TABLE IF EXISTS archived_employees CASCADE;
DROP TABLE IF EXISTS payrolls CASCADE;
DROP TABLE IF EXISTS work_records CASCADE;
DROP TABLE IF EXISTS employees CASCADE;
DROP TABLE IF EXISTS positions CASCADE;
DROP TABLE IF EXISTS departments CASCADE;

-- ---------------- departments ----------------
CREATE TABLE departments (
                             id   INTEGER      PRIMARY KEY,
                             name VARCHAR(100) NOT NULL,
                             CONSTRAINT departments_name_unique UNIQUE (name)
);

-- ---------------- positions ----------------
-- The job title is free text: the manager types any title they want.
CREATE TABLE positions (
                           id          INTEGER       PRIMARY KEY,
                           title       VARCHAR(100)  NOT NULL,
                           hourly_rate NUMERIC(10,2) NOT NULL,
                           allowances  NUMERIC(10,2) NOT NULL DEFAULT 0,
                           CONSTRAINT positions_hourly_rate_check CHECK (hourly_rate >= 0),
                           CONSTRAINT positions_allowances_check  CHECK (allowances >= 0)
);

-- ---------------- employees ----------------
-- Every employee needs a department and a position (the Employee
-- constructor rejects null), so both columns are NOT NULL.
-- Usernames are compared case-insensitively in the code, so the
-- unique index is on lower(username).
CREATE TABLE employees (
                           id            INTEGER      PRIMARY KEY,
                           username      VARCHAR(50)  NOT NULL,
                           password_hash VARCHAR(64)  NOT NULL,
                           role          VARCHAR(20)  NOT NULL,
                           is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
                           name          VARCHAR(100) NOT NULL,
                           age           INTEGER      NOT NULL,
                           department_id INTEGER      NOT NULL REFERENCES departments(id),
                           position_id   INTEGER      NOT NULL REFERENCES positions(id),
                           CONSTRAINT employees_age_check           CHECK (age BETWEEN 18 AND 70),
                           CONSTRAINT employees_role_check          CHECK (lower(role) IN ('manager', 'employee')),
                           CONSTRAINT employees_password_hash_check CHECK (password_hash ~ '^[0-9a-f]{64}$')
    );
CREATE UNIQUE INDEX employees_username_unique ON employees (lower(username));

-- ---------------- work_records ----------------
-- One record per employee per month (PayrollManager enforces this),
-- and WorkRecord only accepts 4-digit record ids.
CREATE TABLE work_records (
                              id           INTEGER      PRIMARY KEY,
                              employee_id  INTEGER      NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                              month        INTEGER      NOT NULL,
                              year         INTEGER      NOT NULL,
                              hours_worked NUMERIC(6,2) NOT NULL,
                              CONSTRAINT work_records_month_check    CHECK (month BETWEEN 1 AND 12),
    CONSTRAINT work_records_year_check     CHECK (year > 0),
    CONSTRAINT work_records_hours_check    CHECK (hours_worked >= 0),
    CONSTRAINT work_records_id_check       CHECK (id BETWEEN 1000 AND 9999),
    CONSTRAINT work_records_period_unique  UNIQUE (employee_id, month, year)
);

-- ---------------- payrolls ----------------
-- The amounts are stored, not recalculated on load: a payroll keeps
-- the numbers it was processed with, even if the rates change later.
CREATE TABLE payrolls (
                          id               INTEGER       PRIMARY KEY,
                          employee_id      INTEGER       NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                          work_record_id   INTEGER       NOT NULL REFERENCES work_records(id) ON DELETE CASCADE,
                          position_id      INTEGER       NOT NULL REFERENCES positions(id),
                          month            INTEGER       NOT NULL,
                          year             INTEGER       NOT NULL,
                          gross            NUMERIC(12,2) NOT NULL,
                          tax              NUMERIC(12,2) NOT NULL,
                          total_deductions NUMERIC(12,2) NOT NULL,
                          net              NUMERIC(12,2) NOT NULL,
                          bonus            NUMERIC(12,2) NOT NULL DEFAULT 0,
                          CONSTRAINT payrolls_month_check   CHECK (month BETWEEN 1 AND 12),
    CONSTRAINT payrolls_year_check    CHECK (year > 0),
    CONSTRAINT payrolls_period_unique UNIQUE (employee_id, month, year)
);

-- ---------------- deductions ----------------
-- One row per deduction instead of the ";" separated text in the old
-- payrolls.txt line. Deleting a payroll deletes its deductions.
CREATE TABLE deductions (
                            id          INTEGER       PRIMARY KEY,
                            payroll_id  INTEGER       NOT NULL REFERENCES payrolls(id) ON DELETE CASCADE,
                            type        VARCHAR(50)   NOT NULL,
                            amount      NUMERIC(12,2) NOT NULL,
                            description TEXT,
                            CONSTRAINT deductions_amount_check CHECK (amount >= 0)
);

-- ---------------- archive of removed employees ----------------
CREATE TABLE archived_employees (
                                    id              BIGSERIAL    PRIMARY KEY,
                                    archived_at     TIMESTAMP    NOT NULL DEFAULT now(),
                                    employee_id     INTEGER      NOT NULL,
                                    username        VARCHAR(50)  NOT NULL,
                                    name            VARCHAR(100) NOT NULL,
                                    role            VARCHAR(20)  NOT NULL,
                                    age             INTEGER      NOT NULL,
                                    department_name VARCHAR(100),
                                    position_name   VARCHAR(100)
);

CREATE TABLE archived_work_records (
                                       archive_id   BIGINT       NOT NULL REFERENCES archived_employees(id) ON DELETE CASCADE,
                                       record_id    INTEGER      NOT NULL,
                                       month        INTEGER      NOT NULL,
                                       year         INTEGER      NOT NULL,
                                       hours_worked NUMERIC(6,2) NOT NULL
);

CREATE TABLE archived_payrolls (
                                   archive_id       BIGINT        NOT NULL REFERENCES archived_employees(id) ON DELETE CASCADE,
                                   payroll_id       INTEGER       NOT NULL,
                                   month            INTEGER       NOT NULL,
                                   year             INTEGER       NOT NULL,
                                   gross            NUMERIC(12,2) NOT NULL,
                                   tax              NUMERIC(12,2) NOT NULL,
                                   total_deductions NUMERIC(12,2) NOT NULL,
                                   net              NUMERIC(12,2) NOT NULL
);

COMMIT;
