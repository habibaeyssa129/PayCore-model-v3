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

CREATE TABLE departments (
                             id   INTEGER      PRIMARY KEY,
                             name VARCHAR(100) NOT NULL,
                             CONSTRAINT departments_name_unique UNIQUE (name)
);

CREATE TABLE positions (
                           id          INTEGER       PRIMARY KEY,
                           title       VARCHAR(100)  NOT NULL,
                           hourly_rate NUMERIC(10,2) NOT NULL,
                           allowances  NUMERIC(10,2) NOT NULL DEFAULT 0,
                           CONSTRAINT positions_hourly_rate_check CHECK (hourly_rate >= 0),
                           CONSTRAINT positions_allowances_check  CHECK (allowances >= 0)
);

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

CREATE TABLE deductions (
                            id          INTEGER       PRIMARY KEY,
                            payroll_id  INTEGER       NOT NULL REFERENCES payrolls(id) ON DELETE CASCADE,
                            type        VARCHAR(50)   NOT NULL,
                            amount      NUMERIC(12,2) NOT NULL,
                            description TEXT,
                            CONSTRAINT deductions_amount_check CHECK (amount >= 0)
);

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
