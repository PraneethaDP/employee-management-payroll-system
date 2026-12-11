package ems.test;

import ems.model.AttendanceSummary;
import ems.model.Employee;
import ems.ui.AppContext;
import ems.util.EMSException;

import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Attendance management tests (Phase 9): marking, correction, views,
 * percentage calculation, invalid dates and restart persistence.
 */
public final class AttendanceTests {

    private AttendanceTests() {
    }

    public static void run(TestRecorder r) throws EMSException {
        System.out.println("\n== MODULE: ATTENDANCE MANAGEMENT ==");
        AppContext app = AppContext.forTests("t9att");
        ems.model.Department it = app.departments().byName("IT");
        LocalDate today = LocalDate.now();
        Employee employee = app.employees().addEmployee("Arjun Verma", 35,
                "arjun.v@company.com", "+919899887766", it,
                "Team Lead", 42000, LocalDate.of(2022, 8, 1));
        int id = employee.getEmployeeId();

        app.attendance().markPresent(id, today);
        r.check("TC-ATT-01", "Attendance", "Mark attendance as PRESENT",
                "One PRESENT record stored for today",
                app.attendance().getAllRecords().stream()
                        .anyMatch(a -> a.getDate().equals(today) && a.isPresent())
                        && app.attendance().getAllAttendanceOfEmployee(id).size() == 1);

        app.attendance().markAbsent(id, today.minusDays(1));
        r.check("TC-ATT-02", "Attendance", "Mark attendance as ABSENT",
                "One ABSENT record stored for yesterday",
                app.attendance().getAllRecords().stream()
                        .anyMatch(a -> a.getDate().equals(today.minusDays(1)) && !a.isPresent()));

        r.expectFail("TC-ATT-03", "Attendance",
                "Mark attendance for a nonexistent employee",
                "EMSException: No employee found ...",
                () -> app.attendance().markPresent(9999, today));

        app.attendance().markPresent(id, today); // duplicate day -> correction
        r.check("TC-ATT-04", "Attendance",
                "Duplicate attendance for the same date corrects instead of duplicating",
                "Still two records, today remains PRESENT",
                app.attendance().getAllAttendanceOfEmployee(id).size() == 2
                        && app.attendance().getAllRecords().stream()
                                .anyMatch(a -> a.getDate().equals(today) && a.isPresent()));

        app.attendance().markAbsent(id, today.minusDays(2));
        app.attendance().markPresent(id, today.minusDays(2)); // update again
        r.check("TC-ATT-05", "Attendance", "Update attendance status",
                "Record shows PRESENT after re-marking",
                app.attendance().getAllRecords().stream()
                        .filter(a -> a.getDate().equals(today.minusDays(2)))
                        .findFirst().orElseThrow().isPresent());

        app.attendance().markPresent(id, today.minusDays(3));
        List<ems.model.Attendance> individual =
                app.attendance().getAllAttendanceOfEmployee(id);
        r.check("TC-ATT-06", "Attendance", "View individual attendance history",
                "Four records, all belonging to this employee",
                individual.size() == 4 && individual.stream()
                        .allMatch(a -> a.getEmployeeId() == id));

        List<ems.model.Attendance> monthly =
                app.attendance().getRecordsForMonth(YearMonth.from(today));
        r.check("TC-ATT-07", "Attendance", "View monthly attendance records",
                "Month view contains the four marked days",
                monthly.size() == 4);

        AttendanceSummary summary =
                app.attendance().getAttendanceSummary(id, YearMonth.from(today));
        r.check("TC-ATT-08", "Attendance", "Attendance percentage calculation",
                "75.00 percent (3 present of 4 recorded)",
                summary.getAttendancePercentage() == 75.00
                        && summary.getPresentDays() == 3
                        && summary.getRecordedDays() == 4);

        r.expectFail("TC-ATT-09", "Attendance", "Invalid date: future day",
                "EMSException: future date not allowed",
                () -> app.attendance().markPresent(id, today.plusDays(1)));

        r.expectFail("TC-ATT-10", "Attendance", "Invalid date: before joining date",
                "EMSException: date before joining",
                () -> app.attendance().markPresent(id,
                        employee.getJoiningDate().minusDays(1)));

        AppContext restarted = AppContext.forTests("t9att");
        r.check("TC-ATT-11", "Attendance", "Attendance persists after restart",
                "Reloaded context still holds four records",
                restarted.attendance().getAllRecords().size() == 4);

        // Direct repository restart check (same wiring the panels use).
        ems.repository.AttendanceRepository direct =
                new ems.repository.AttendanceRepository(Paths.get(
                        java.nio.file.Paths.get("data").toString(),
                        "test-t9att-attendance.dat"));
        r.check("TC-ATT-12", "Attendance", "Repository reload keeps records",
                "Repository count equals four",
                direct.count() == 4);

        TestRecorder.cleanupTag("t9att");
    }
}
