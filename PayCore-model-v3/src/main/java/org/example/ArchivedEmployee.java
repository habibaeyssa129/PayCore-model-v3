package org.example;

import java.time.LocalDateTime;
import java.util.List;

public record ArchivedEmployee(long archiveId, int employeeId, String username, String name, String role, int age,
                               String departmentName, String positionName, LocalDateTime archivedAt,
                               List<ArchivedWorkRecord> workRecords, List<ArchivedPayroll> payrolls) {

    public record ArchivedWorkRecord(int recordId, int month, int year, double hoursWorked) {
    }

    public record ArchivedPayroll(int payrollId, int month, int year, double gross, double tax,
                                  double totalDeductions, double net) {
    }
}
