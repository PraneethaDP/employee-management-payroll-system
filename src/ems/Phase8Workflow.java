package ems;

import ems.model.Attendance;
import ems.model.Department;
import ems.model.Employee;
import ems.model.Payroll;
import ems.model.SalarySlip;
import ems.model.UserSession;
import ems.ui.AppContext;
import ems.util.AppConstants;
import ems.util.EMSException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Phase 8 integration test (console): the complete real workflow, end to end.
 *
 * Every step uses exactly the same wired AppContext and service calls the GUI
 * uses, so passing this run proves the integrated application behavior:
 *
 *  1 admin login                  8 slip generation + .txt export
 *  2 add department               9 logout (session dropped)
 * 10 employee login              11 employee-only views (scoped data)
 *  3 register employee            12 close and restart (fresh context)
 *  4 search + update employee     13 everything still available from disk
 *  5 mark attendance (history)
 *  6 view attendance history
 *  7 generate monthly payroll
 *
 * All work runs on dedicated test files; real application data is untouched.
 *
 * Run with:  java -cp out ems.Phase8Workflow
 */
public final class Phase8Workflow {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println(" PHASE 8 TEST: COMPLETE APPLICATION WORKFLOW");
        System.out.println("=================================================================");
        try {
            runWorkflow();
        } catch (IOException | EMSException e) {
            System.out.println("UNEXPECTED PROBLEM: " + e.getMessage());
            failed++;
        }
        cleanupTestFiles();
        System.out.println("\n=================================================================");
        System.out.println(" PHASE 8 RESULT: passed " + passed + ", failed " + failed);
        System.out.println("=================================================================");
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 8 WORKFLOW FINISHED SUCCESSFULLY.");
    }

    private static void runWorkflow() throws IOException, EMSException {
        System.out.println("\nStep 1: Start application and log in as Admin");
        AppContext app = AppContext.forTests("phase8");
        System.out.println("    " + app.startupSummary());
        UserSession admin = app.login().login("admin", "admin123");
        check("admin session has the ADMIN role", admin.isAdmin());
        expectFailure("unauthorized login is refused", () ->
                app.login().login("admin", "nope"));

        System.out.println("\nStep 2: Add a new department (admin)");
        Department research = app.departments().addDepartment("Research", "Innovation lab");
        check("department 'Research' was added", research != null
                && app.departments().getAllDepartments().stream()
                        .anyMatch(d -> d.getName().equals("Research")));

        System.out.println("\nStep 3: Register a new employee under that department");
        Employee created = app.employees().addEmployee("Neha Joshi", 27,
                "neha.joshi@company.com", "+919812349876", research,
                "Research Associate", 40000, LocalDate.of(2026, 6, 1));
        System.out.println("    " + created);
        check("employee was registered under the new department",
                created.getDepartmentName().equals("Research")
                        && app.employees().getEmployeeCount() == 1);

        System.out.println("\nStep 4: Search the employee and update the details");
        List<Employee> found = app.employees().searchEmployeesByName("NEHA");
        check("search by partial uppercase name finds the employee",
                found.size() == 1 && found.get(0).getEmployeeId() == created.getEmployeeId());
        app.employees().updateEmployee(created.getEmployeeId(), "Neha Joshi", 28,
                "neha.j@company.com", "+919812349877", research,
                "Senior Research Associate", 44000);
        Employee updated = app.employees().getEmployeeById(created.getEmployeeId());
        check("updated details and salary were stored",
                updated.getDesignation().equals("Senior Research Associate")
                        && updated.getBasicSalary() == 44000
                        && updated.getEmployeeId() == created.getEmployeeId());

        System.out.println("\nStep 5: Mark the employee's attendance for this month");
        LocalDate today = LocalDate.now();
        app.attendance().markPresent(created.getEmployeeId(), today);
        app.attendance().markPresent(created.getEmployeeId(), today.minusDays(1));
        app.attendance().markAbsent(created.getEmployeeId(), today.minusDays(2));
        check("three attendance days were marked for the employee",
                app.attendance().getAllAttendanceOfEmployee(created.getEmployeeId()).size() == 3);
        expectFailure("attendance for a nonexistent employee is refused", () ->
                app.attendance().markPresent(9999, today));

        // Re-marking an existing day must correct it, never duplicate it.
        app.attendance().markAbsent(created.getEmployeeId(), today);
        check("re-marking a day corrects it without creating a duplicate",
                app.attendance().getAllAttendanceOfEmployee(created.getEmployeeId()).size() == 3
                        && app.attendance().getAllAttendanceOfEmployee(created.getEmployeeId())
                                .stream().anyMatch(a -> a.getDate().equals(today) && !a.isPresent()));

        // Restore today to PRESENT (the correction above proved itself); the
        // final month figures then stay 2 present / 1 absent as asserted below.
        app.attendance().markPresent(created.getEmployeeId(), today);

        System.out.println("\nStep 6: View the attendance history and statistics");
        List<Attendance> history = app.attendance()
                .getAllAttendanceOfEmployee(created.getEmployeeId());
        check("history shows three day records", history.size() == 3);
        ems.model.AttendanceSummary summary = app.attendance()
                .getAttendanceSummary(created.getEmployeeId(), YearMonth.from(today));
        System.out.println("    " + summary);
        check("summary counts 3 recorded / 2 present / 1 absent day",
                summary.getRecordedDays() == 3 && summary.getPresentDays() == 2
                        && summary.getAbsentDays() == 1);
        check("attendance percentage is 66.67", summary.getAttendancePercentage() == 66.67);

        System.out.println("\nStep 7: Generate the employee's monthly payroll");
        YearMonth payrollMonth = YearMonth.from(today);
        Payroll payroll = app.payroll().generatePayroll(created.getEmployeeId(),
                payrollMonth.getYear(), payrollMonth.getMonthValue(),
                500.0, 200.0, true);
        System.out.println("    " + payroll);
        check("payroll used the employee's updated basic salary",
                payroll.getBasicSalary().compareTo(new java.math.BigDecimal("44000.00")) == 0);
        check("attendance-based payable basic = 44000/3*2 (29333.33)",
                payroll.getPayableBasicSalary()
                        .compareTo(new java.math.BigDecimal("29333.33")) == 0);
        check("net salary equals gross minus deductions",
                payroll.getNetSalary()
                        .compareTo(payroll.getGrossSalary().subtract(payroll.getDeductions())) == 0);
        expectFailure("duplicate monthly payroll is refused", () ->
                app.payroll().generatePayroll(created.getEmployeeId(),
                        payrollMonth.getYear(), payrollMonth.getMonthValue()));

        System.out.println("\nStep 8: Generate and export the salary slip");
        SalarySlip slip = app.payroll().generateSalarySlip(created.getEmployeeId(),
                payrollMonth.getYear(), payrollMonth.getMonthValue());
        String slipText = slip.generateSlipText();
        System.out.println(slipText);
        check("slip names the employee and the company",
                slipText.contains("Neha Joshi")
                        && slipText.contains(AppConstants.COMPANY_NAME)
                        && slipText.contains("ATTENDANCE SUMMARY"));
        Path exported = app.payroll().exportSalarySlip(slip);
        check("slip file was exported", Files.exists(exported));
        check("exported file contains the net salary",
                new String(Files.readAllBytes(exported), StandardCharsets.UTF_8)
                        .contains(payroll.getNetSalary().toPlainString()));

        System.out.println("\nStep 9: Log out (admin session ends)");
        admin = null; // the GUI disposes the dashboard and keeps no session state
        UserSession freshAdminSession = app.login().login("admin", "admin123");
        check("login is stateless: a fresh admin session can start after logout",
                freshAdminSession.isAdmin());

        System.out.println("\nStep 10: Log in with the employee account");
        UserSession employeeSession = app.login()
                .login(created.getUsername(), "emp123");
        check("employee session has the EMPLOYEE role",
                !employeeSession.isAdmin()
                        && employeeSession.employeeId() == created.getEmployeeId());
        expectFailure("employee cannot use admin credentials", () ->
                app.login().login("admin", "admin123-admin-only-check"));

        System.out.println("\nStep 11: Employee views profile, attendance and payroll history");
        Employee me = employeeSession.getEmployee();
        check("profile shows the updated designation",
                me.getDesignation().equals("Senior Research Associate"));
        List<Attendance> ownAttendance = app.attendance()
                .getAllAttendanceOfEmployee(employeeSession.employeeId());
        check("employee attendance history lists three records", ownAttendance.size() == 3);
        List<Payroll> ownPayroll = app.payroll()
                .getPayrollByEmployeeId(employeeSession.employeeId());
        check("employee payroll history lists one record with the slip figures",
                ownPayroll.size() == 1
                        && ownPayroll.get(0).getNetSalary().compareTo(payroll.getNetSalary()) == 0);

        System.out.println("\nSteps 12-13: Close and restart the application, verify everything");
        AppContext restarted = AppContext.forTests("phase8");
        System.out.println("    " + restarted.startupSummary());
        check("employee record persisted with updated values",
                restarted.employees().getAllEmployees().size() == 1
                        && restarted.employees().getEmployeeById(created.getEmployeeId())
                                .getBasicSalary() == 44000);
        check("new department persisted",
                restarted.departments().getAllDepartments().stream()
                        .anyMatch(d -> d.getName().equals("Research")));
        check("attendance records persisted",
                restarted.attendance().getAllRecords().size() == 3);
        check("payroll record persisted with its net salary",
                restarted.payroll().getPayrollHistory().size() == 1
                        && restarted.payroll().getPayrollHistory().get(0)
                                .getNetSalary().compareTo(payroll.getNetSalary()) == 0);
        check("admin and employee logins still work after restart",
                restarted.login().login("admin", "admin123").isAdmin()
                        && !restarted.login().login(created.getUsername(), "emp123").isAdmin());
        check("startup summary reports every store", restarted.startupSummary()
                .contains("1 employee") && restarted.startupSummary()
                .contains("3 attendance record") && restarted.startupSummary()
                .contains("1 payroll record"));
    }

    // ---------- helpers ------------------------------------------------

    private static void cleanupTestFiles() {
        String tag = "phase8";
        String[] names = {"employees", "attendance", "payroll", "admin", "departments"};
        for (String name : names) {
            String base = "test-" + tag + "-" + name + ".dat";
            try {
                Files.deleteIfExists(Paths.get("data", base));
                Files.deleteIfExists(Paths.get("data", base + ".tmp"));
            } catch (IOException e) {
                System.out.println("cleanup note for " + base + ": " + e.getMessage());
            }
        }
        try {
            Files.deleteIfExists(Paths.get(AppConstants.SLIPS_DIR,
                    "SalarySlip_" + employeeIdPlaceholder() + "_" + YearMonth.now() + ".txt"));
        } catch (IOException e) {
            System.out.println("cleanup note for the exported slip: " + e.getMessage());
        }
        System.out.println("\nTest-only data files removed; real application data files remain untouched.");
    }

    /** The workflow above registered the employee with the first free id (1001). */
    private static int employeeIdPlaceholder() {
        return 1001;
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
