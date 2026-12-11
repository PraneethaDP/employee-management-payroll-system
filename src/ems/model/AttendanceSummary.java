package ems.model;

import java.time.YearMonth;

/**
 * Monthly attendance statistics for one employee (model class).
 *
 * Holds the counted result instead of the raw records, so tables, payroll and
 * the dashboard can all consume the same small object:
 *
 * - daysInMonth: calendar length of the month (31 for December).
 * - recordedDays: days that were actually marked for this employee.
 * - presentDays / absentDays: the PRESENT and ABSENT share of those days.
 * - attendancePercentage: presentDays relative to recordedDays.
 *
 * The phase plan's "total working days" is represented by recordedDays - the
 * number of days the company registered for that employee in that month.
 */
public class AttendanceSummary {

    private final int employeeId;
    private final YearMonth month;
    private final int daysInMonth;
    private final int recordedDays;
    private final int presentDays;
    private final int absentDays;

    public AttendanceSummary(int employeeId, YearMonth month, int daysInMonth,
                            int recordedDays, int presentDays, int absentDays) {
        this.employeeId = employeeId;
        this.month = month;
        this.daysInMonth = daysInMonth;
        this.recordedDays = recordedDays;
        this.presentDays = presentDays;
        this.absentDays = absentDays;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public YearMonth getMonth() {
        return month;
    }

    public int getDaysInMonth() {
        return daysInMonth;
    }

    public int getRecordedDays() {
        return recordedDays;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    /** Percentage of PRESENT days among the recorded days (0 when nothing was marked). */
    public double getAttendancePercentage() {
        if (recordedDays == 0) {
            return 0.0;
        }
        return Math.round(presentDays * 10000.0 / recordedDays) / 100.0;
    }

    @Override
    public String toString() {
        return "SUMMARY employee " + employeeId + " | " + month
                + " | month days " + daysInMonth
                + " | recorded " + recordedDays
                + " | present " + presentDays
                + " | absent " + absentDays
                + " | attendance " + String.format("%.2f%%", getAttendancePercentage());
    }
}
