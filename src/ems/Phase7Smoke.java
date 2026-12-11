package ems;

import ems.model.Department;
import ems.model.Employee;
import ems.model.Payroll;
import ems.model.UserSession;
import ems.ui.AppContext;
import ems.util.EMSException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

/**
 * Phase 7 smoke test (console).
 *
 * The interactive Swing screens cannot be clicked by an automated run, so this
 * program verifies everything the screens depend on through the exact same
 * wired object graph (AppContext.forTests) that Main builds for the GUI:
 * role-based login for both roles, department operations including the
 * in-use deletion guard, today's present/absent counts for the dashboard
 * cards, payroll generation through the context, and the employee-deletion
 * cleanup wired in the context. All work runs on dedicated test files.
 *
 * Run with:  java -cp out ems.Phase7Smoke
 */
public final class Phase7Smoke {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println(" PHASE 7 SMOKE TEST: GUI BACKEND WIRING");
        System.out.println("=================================================================");
        try {
            runTests();
        } catch (IOException | EMSException e) {
            System.out.println("UNEXPECTED PROBLEM: " + e.getMessage());
            failed++;
        }
        cleanupTestFiles();
        System.out.println("\n=================================================================");
        System.out.println(" PHASE 7 RESULT: passed " + passed + ", failed " + failed);
        System.out.println("=================================================================");
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 7 SMOKE TEST FINISHED SUCCESSFULLY.");
    }

    private static void runTests() throws IOException, EMSException {
        System.out.println("\n[1] Build the wired application context (test files)");
        AppContext context = AppContext.forTests("phase7");
        check("context exposes all five services",
                context.employees() != null && context.attendance() != null
                        && context.payroll() != null && context.departments() != null
                        && context.login() != null);
        check("department names feed the GUI combo boxes",
                context.departmentNames().size() == 5);

        System.out.println("\n[2] Login: admin role and employee role");
        UserSession admin = context.login().login("admin", "admin123");
        check("admin/admin123 logs in as ADMIN",
                admin != null && admin.isAdmin());
        expectFailure("wrong password is rejected", () ->
                context.login().login("admin", "wrong"));
        expectFailure("empty username is rejected", () ->
                context.login().login("  ", "admin123"));

        Department it = context.departments().byName("IT");
        Employee created = context.employees().addEmployee("Ravi Kumar", 30,
                "ravi.k@company.com", "+919876543210", it,
                "Software Engineer", 50000, LocalDate.of(2023, 4, 10));
        UserSession employeeSession = context.login().login(created.getUsername(), "emp123");
        check("employee login e<id>/emp123 logs in as EMPLOYEE",
                employeeSession != null && !employeeSession.isAdmin()
                        && employeeSession.employeeId() == created.getEmployeeId());
        check("session shows the employee display name",
                employeeSession.getDisplayName().contains(created.getName()));

        System.out.println("\n[3] Department operations used by the department screen");
        Department added = context.departments().addDepartment("Research", "R&D projects");
        check("new department is added with a fresh id", added.getDepartmentId() > 5);
        expectFailure("duplicate department name is rejected", () ->
                context.departments().addDepartment("research", "duplicate"));
        context.departments().updateDepartment(added.getDepartmentId(),
                "Research and Innovation", "R&D projects");
        check("department update applies the new name",
                context.departments().getAllDepartments().stream()
                        .anyMatch(d -> d.getName().equals("Research and Innovation")));
        check("employee count per department works",
                context.departments().employeeCountOf(it) == 1);
        expectFailure("deleting a department still in use is rejected", () ->
                context.departments().deleteDepartment(it.getDepartmentId()));
        context.departments().deleteDepartment(added.getDepartmentId());
        check("unused department can be deleted",
                context.departments().getAllDepartments().stream()
                        .noneMatch(d -> d.getName().equals("Research and Innovation")));

        System.out.println("\n[4] Dashboard figures: today's attendance counts");
        LocalDate today = LocalDate.now();
        check("present/absent counts start at zero",
                context.attendance().getPresentCountForDate(today) == 0
                        && context.attendance().getAbsentCountForDate(today) == 0);
        context.attendance().markPresent(created.getEmployeeId(), today);
        check("marking PRESENT today raises the present count",
                context.attendance().getPresentCountForDate(today) == 1);
        check("absent count stays zero", context.attendance().getAbsentCountForDate(today) == 0);

        System.out.println("\n[5] Payroll generation through the GUI context");
        Payroll payroll = context.payroll().generatePayroll(created.getEmployeeId(),
                today.getYear(), today.getMonthValue(), 0.0, 0.0, false);
        check("payroll generated with expected net salary",
                payroll.getNetSalary().compareTo(new java.math.BigDecimal("61650.00")) == 0);
        java.util.List<Payroll> history =
                context.payroll().getPayrollByEmployeeId(created.getEmployeeId());
        check("history shows the generated record", history.size() == 1);
        check("salary slip builds for the generated month",
                context.payroll().generateSalarySlip(created.getEmployeeId(),
                        today.getYear(), today.getMonthValue()) != null);

        System.out.println("\n[6] Employee deletion cleans attendance and payroll (context wiring)");
        context.employees().deleteEmployee(created.getEmployeeId());
        check("employee removed", context.employees().getEmployeeCount() == 0);
        check("attendance cleaned for the deleted employee",
                context.attendance().getAllRecords().stream()
                        .noneMatch(a -> a.getEmployeeId() == created.getEmployeeId()));
        check("payroll cleaned for the deleted employee",
                context.payroll().getPayrollHistory().isEmpty());

        System.out.println("\n[7] Restart persistence through a second context");
        AppContext reloaded = AppContext.forTests("phase7");
        check("employee stays deleted after reload",
                reloaded.employees().getEmployeeCount() == 0);
        check("department catalog persisted with five departments",
                reloaded.departments().getAllDepartments().size() == 5);
        check("admin login still works after reload",
                reloaded.login().login("admin", "admin123").isAdmin());
    }

    // ---------- helpers ------------------------------------------------

    private static void cleanupTestFiles() {
        String tag = "phase7";
        String[] names = {"employees", "attendance", "payroll", "admin", "departments"};
        for (String name : names) {
            String base = "test-" + tag + "-" + name + ".dat";
            try {
                Path file = Paths.get("data", base);
                Files.deleteIfExists(file);
                Files.deleteIfExists(Paths.get("data", base + ".tmp"));
            } catch (IOException e) {
                System.out.println("cleanup note for " + base + ": " + e.getMessage());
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
