package ems.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * One attendance entry: employee, calendar day, PRESENT or ABSENT (model class).
 *
 * The status is an enum instead of a free String, so it is impossible to store
 * "Presnt" or "holiday " by mistake. Monthly statistics later only have to count
 * entries with Status.PRESENT / Status.ABSENT.
 */
public class Attendance implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Status {
        PRESENT, ABSENT;

        @Override
        public String toString() {
            return name(); // prints "PRESENT" / "ABSENT"
        }
    }

    private final int attendanceId;
    private final int employeeId;
    private final LocalDate date;
    private Attendance.Status status;

    public Attendance(int attendanceId, int employeeId, LocalDate date, Attendance.Status status) {
        if (date == null || status == null) {
            throw new IllegalArgumentException("Attendance date and status are required.");
        }
        this.attendanceId = attendanceId;
        this.employeeId = employeeId;
        this.date = date;
        this.status = status;
    }

    public int getAttendanceId() {
        return attendanceId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public LocalDate getDate() {
        return date;
    }

    public Attendance.Status getStatus() {
        return status;
    }

    /** Marks are corrected, never duplicated: same record, new status. */
    public void setStatus(Attendance.Status status) {
        this.status = status;
    }

    public boolean isPresent() {
        return status == Status.PRESENT;
    }

    @Override
    public String toString() {
        return "ATTENDANCE #" + attendanceId + " | employee " + employeeId
                + " | " + date + " | " + status;
    }
}
