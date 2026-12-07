package org.example;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One employee who was removed, with the records kept for them.
 *
 * Read only: the archive tables are written by ArchiveDao when an employee
 * is removed, and nothing in the application changes them afterwards.
 */
public record ArchivedEmployee(long archiveId, int employeeId, String username, String name, String role, int age,
                               String departmentName, String positionName, LocalDateTime archivedAt,
                               List<ArchivedWorkRecord> workRecords, List<ArchivedPayroll> payrolls) {

    /** One work record kept for an archived employee. */
    public record ArchivedWorkRecord(int recordId, int month, int year, double hoursWorked) {
    }

    /** One payroll kept for an archived employee. */
    public record ArchivedPayroll(int payrollId, int month, int year, double gross, double tax,
                                  double totalDeductions, double net) {
    }
}
