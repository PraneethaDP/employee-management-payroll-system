package ems;

import ems.model.Admin;
import ems.model.Attendance;
import ems.model.AttendanceSummary;
import ems.model.Department;
import ems.repository.AdminRepository;
import ems.repository.AttendanceRepository;
import ems.repository.DepartmentRepository;
import ems.repository.EmployeeRepository;
import ems.service.AttendanceService;
import ems.service.EmployeeService;
import ems.util.EMSException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Phase 5 test program: attendance management (console only).
 *
 * Runs on dedicated test files (data/test-phase5-*.dat) so real application
 * data stays untouched. Restart persistence is verified by constructing fresh
 * repositories from the same files, exactly like reopening the application.
 *
 * Run with:  java -cp out ems.Phase5Demo
 */
public final class Phase5Demo {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println(" PHASE 5 TEST: ATTENDANCE MANAGEMENT");
        System.out.println("=================================================================");

        try {
            runTests();
        } catch (IOException | EMSException e) {
            System.out.println("UNEXPECTED PROBLEM: " + e.getMessage());
            failed++;
        }

        cleanupTestFiles();

        System.out.println("\n=================================================================");
        System.out.println(" PHASE 5 RESULT: passed " + passed + ", failed " + failed);
        System.out.println("=================================================================");
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 5 TEST FINISHED SUCCESSFULLY.");
    }

    private static void runTests() throws IOException, EMSException {
        Path employeeFile = Paths.get("data", "test-phase5-employees.dat");
        Path attendanceFile = Paths.get("data", "test-phase5-attendance.dat");
        Files.deleteIfExists(employeeFile);
        Files.deleteIfExists(attendanceFile);

        YearMonth month = YearMonth.of(2026, 12);

        System.out.println("\n[1] Prepare two employees whose attendance will be marked");
        EmployeeRepository employeeRepo = new EmployeeRepository(employeeFile);
        AttendanceRepository attendanceRepo = new AttendanceRepository(attendanceFile);
        EmployeeService employeeService = new EmployeeService(employeeRepo, attendanceRepo);
        AttendanceService attendanceService = new AttendanceService(attendanceRepo, employeeService);
        Department it = new DepartmentRepository().byName("IT");
        Department hr = new DepartmentRepository().byName("HR");
        employeeService.addEmployee(2001, "Ravi Kumar", 30, "ravi.k@company.com",
                "+919876543210", it, "Software Engineer", 50000, LocalDate.of(2023, 4, 10));
        employeeService.addEmployee(2002, "Meena Sharma", 28, "meena.s@company.com",
                "+919812345678", hr, "HR Executive", 35000, LocalDate.of(2024, 1, 15));
        check("two employees prepared", employeeService.getEmployeeCount() == 2);

        System.out.println("\n[2] Mark attendance for December 2026");
        attendanceService.markPresent(2001, LocalDate.of(2026, 12, 1));
        attendanceService.markPresent(2001, LocalDate.of(2026, 12, 2));
        attendanceService.markAbsent(2001, LocalDate.of(2026, 12, 3));
        attendanceService.markPresent(2001, LocalDate.of(2026, 12, 4));
        attendanceService.markPresent(2001, LocalDate.of(2026, 12, 5));
        attendanceService.markPresent(2002, LocalDate.of(2026, 12, 1));
        attendanceService.markAbsent(2002, LocalDate.of(2026, 12, 2));
        check("seven records stored", attendanceService.getTotalRecordCount() == 7);

        System.out.println("\n[3] Re-marking a day corrects it instead of duplicating");
        Attendance corrected = attendanceService.markPresent(2001, LocalDate.of(2026, 12, 3));
        check("record still exists after correction", corrected != null && corrected.isPresent());
        check("no duplicate was created (still 7 records)",
                attendanceService.getTotalRecordCount() == 7);
        Attendance storedAgain = attendanceRepo
                .findByEmployeeAndDate(2001, LocalDate.of(2026, 12, 3)).orElse(null);
        check("stored record shows PRESENT after correction",
                storedAgain != null && storedAgain.isPresent());

        System.out.println("\n[4] Mark one more day for employee 2001");
        attendanceService.markAbsent(2001, LocalDate.of(2026, 12, 6));

        System.out.println("\n[5] Display monthly attendance of employee 2001");
        List<Attendance> monthly = attendanceService.getMonthlyAttendance(2001, month);
        check("month view shows six days for 2001", monthly.size() == 6);
        for (Attendance record : monthly) {
            System.out.println("    " + record);
        }
        check("month view contains no other employee",
                monthly.stream().allMatch(a -> a.getEmployeeId() == 2001));

        System.out.println("\n[6] Monthly summary and total working days of employee 2001");
        AttendanceSummary summary = attendanceService.getAttendanceSummary(2001, month);
        System.out.println("    " + summary);
        check("summary counts six recorded days (total working days)",
                summary.getRecordedDays() == 6);
        check("summary counts five present days", summary.getPresentDays() == 5);
        check("summary counts one absent day", summary.getAbsentDays() == 1);
        check("summary knows the month length", summary.getDaysInMonth() == 31);
        check("attendance percentage is 83.33", summary.getAttendancePercentage() == 83.33);

        System.out.println("\n[7] Summary of employee 2002 and month-wide summary list");
        AttendanceSummary meena = attendanceService.getAttendanceSummary(2002, month);
        System.out.println("    " + meena);
        check("employee 2002 has one present day", meena.getPresentDays() == 1);
        check("employee 2002 has one absent day", meena.getAbsentDays() == 1);
        List<AttendanceSummary> allSummaries = attendanceService.getMonthlySummaries(month);
        check("one summary per registered employee", allSummaries.size() == 2);
        for (AttendanceSummary s : allSummaries) {
            System.out.println("    " + s);
        }

        System.out.println("\n[8] Admin view: every record of the month across employees");
        List<Attendance> monthRecords = attendanceService.getRecordsForMonth(month);
        check("admin month view holds eight records", monthRecords.size() == 8);

        System.out.println("\n[9] Invalid marking attempts must be rejected");
        expectFailure("unknown employee 9999", () ->
                attendanceService.markPresent(9999, LocalDate.of(2026, 12, 7)));
        expectFailure("future date", () ->
                attendanceService.markPresent(2001, LocalDate.now().plusDays(2)));
        expectFailure("date before joining date", () ->
                attendanceService.markPresent(2001, LocalDate.of(2023, 4, 9)));
        expectFailure("summary for unknown employee", () ->
                attendanceService.getAttendanceSummary(4321, month));
        check("record count unchanged after invalid attempts",
                attendanceService.getTotalRecordCount() == 8);

        System.out.println("\n[10] Close the application and restart from the same files");
        employeeRepo = null;
        attendanceRepo = null;

        EmployeeRepository employeeRepo2 = new EmployeeRepository(employeeFile);
        AttendanceRepository attendanceRepo2 = new AttendanceRepository(attendanceFile);
        EmployeeService employeeService2 = new EmployeeService(employeeRepo2, attendanceRepo2);
        AttendanceService attendanceService2 = new AttendanceService(attendanceRepo2, employeeService2);

        AttendanceSummary reloaded = attendanceService2.getAttendanceSummary(2001, month);
        System.out.println("    " + reloaded);
        check("records survived the restart",
                attendanceService2.getTotalRecordCount() == 8);
        check("summary after restart matches (6 recorded / 5 present / 1 absent)",
                reloaded.getRecordedDays() == 6 && reloaded.getPresentDays() == 5
                        && reloaded.getAbsentDays() == 1);
        List<Attendance> reloadedMonth =
                attendanceService2.getMonthlyAttendance(2002, month);
        check("employee 2002 month view survived with two days", reloadedMonth.size() == 2);

        System.out.println("\n[11] Deleting an employee removes only that attendance history");
        employeeService2.deleteEmployee(2002);
        check("employee 2002 is gone", employeeService2.findEmployeeById(2002).isEmpty());
        check("six attendance records remain (all of employee 2001)",
                attendanceService2.getTotalRecordCount() == 6
                        && attendanceService2.getAllRecords().stream()
                        .allMatch(a -> a.getEmployeeId() == 2001));

        // Reload once more from disk to prove the cleanup was saved permanently.
        AttendanceRepository attendanceRepo3 = new AttendanceRepository(attendanceFile);
        check("attendance file no longer contains records of employee 2002",
                attendanceRepo3.findByEmployee(2002).isEmpty()
                        && attendanceRepo3.count() == 6);
        check("employee 2001 attendance still intact on disk",
                attendanceRepo3.findByEmployee(2001).size() == 6);

        System.out.println("\n[12] Real application attendance file loads harmlessly");
        AttendanceRepository realRepo = new AttendanceRepository();
        AdminRepository admins = new AdminRepository();
        Admin admin = admins.authenticate("admin", "admin123");
        System.out.println("    real attendance records available: " + realRepo.count());
        System.out.println("    default admin login still works: " + (admin != null));
        check("real attendance.dat loaded without errors", realRepo.count() >= 0);
        check("default admin still authenticates", admin != null);
    }

    // ---------- helpers ------------------------------------------------

    /** Removes test-only files; real application data files are never touched. */
    private static void cleanupTestFiles() {
        String[] testFiles = {"test-phase5-employees.dat", "test-phase5-attendance.dat"};
        for (String name : testFiles) {
            try {
                Files.deleteIfExists(Paths.get("data", name));
                Files.deleteIfExists(Paths.get("data", name + ".tmp"));
            } catch (IOException e) {
                System.out.println("cleanup note for " + name + ": " + e.getMessage());
            }
        }
        System.out.println("\nTest-only data files removed; real application data files remain untouched.");
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("    PASS: " + description);
        } else {
            failed++;
            System.out.println("    FAIL: " + description);
        }
    }

    private static void expectFailure(String caseName, CodeThatCanFail code) {
        try {
            code.run();
            failed++;
            System.out.println("    FAIL: '" + caseName + "' was accepted but must be rejected.");
        } catch (EMSException expected) {
            passed++;
            System.out.println("    PASS: rejected '" + caseName + "' -> " + expected.getMessage());
        }
    }

    @FunctionalInterface
    private interface CodeThatCanFail {
        void run() throws EMSException;
    }
}
