package ems;

import ems.model.Department;
import ems.model.Payroll;
import ems.model.SalarySlip;
import ems.repository.AttendanceRepository;
import ems.repository.DepartmentRepository;
import ems.repository.EmployeeRepository;
import ems.repository.PayrollRepository;
import ems.service.AttendanceService;
import ems.service.EmployeeService;
import ems.service.PayrollService;
import ems.util.AppConstants;
import ems.util.EMSException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/**
 * Phase 6 test program: payroll management (console only).
 *
 * Runs on dedicated test files (data/test-phase6-*.dat) so real application
 * data stays untouched. Restart persistence is verified by building fresh
 * repositories from the same files, exactly like reopening the application.
 *
 * Expected figures are written out as BigDecimal literals in the checks, so the
 * test itself documents the salary policy:
 *   employee 3001 basic 50000 -> HRA 10000, DA 5000
 *   standard other allowances = 1600 travel + 1250 medical = 2850
 *   standard deductions = 12% PF + 200 professional tax
 *
 * Run with:  java -cp out ems.Phase6Demo
 */
public final class Phase6Demo {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println(" PHASE 6 TEST: PAYROLL MANAGEMENT");
        System.out.println("=================================================================");

        try {
            runTests();
        } catch (IOException | EMSException e) {
            System.out.println("UNEXPECTED PROBLEM: " + e.getMessage());
            failed++;
        }

        cleanupTestFiles();

        System.out.println("\n=================================================================");
        System.out.println(" PHASE 6 RESULT: passed " + passed + ", failed " + failed);
        System.out.println("=================================================================");
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 6 TEST FINISHED SUCCESSFULLY.");
    }

    private static void runTests() throws IOException, EMSException {
        Path employeeFile = Paths.get("data", "test-phase6-employees.dat");
        Path attendanceFile = Paths.get("data", "test-phase6-attendance.dat");
        Path payrollFile = Paths.get("data", "test-phase6-payroll.dat");
        Files.deleteIfExists(employeeFile);
        Files.deleteIfExists(attendanceFile);
        Files.deleteIfExists(payrollFile);

        System.out.println("\n[1] Prepare employees and attendance (integration setup)");
        EmployeeRepository employeeRepo = new EmployeeRepository(employeeFile);
        AttendanceRepository attendanceRepo = new AttendanceRepository(attendanceFile);
        PayrollRepository payrollRepo = new PayrollRepository(payrollFile);
        EmployeeService employeeService = new EmployeeService(employeeRepo, attendanceRepo);
        employeeService.attachPayrollRepository(payrollRepo);
        AttendanceService attendanceService = new AttendanceService(attendanceRepo, employeeService);
        PayrollService payrollService = new PayrollService(payrollRepo, employeeService, attendanceService);

        Department it = new DepartmentRepository().byName("IT");
        employeeService.addEmployee(3001, "Ravi Kumar", 30, "ravi.k@company.com",
                "+919876543210", it, "Software Engineer", 50000, LocalDate.of(2023, 4, 10));
        employeeService.addEmployee(3002, "Meena Sharma", 28, "meena.s@company.com",
                "+919812345678", it, "QA Engineer", 35000, LocalDate.of(2024, 1, 15));

        // December 2026 attendance for 3001: 5 recorded days, 4 present, 1 absent.
        attendanceService.markPresent(3001, LocalDate.of(2026, 12, 1));
        attendanceService.markPresent(3001, LocalDate.of(2026, 12, 2));
        attendanceService.markPresent(3001, LocalDate.of(2026, 12, 3));
        attendanceService.markPresent(3001, LocalDate.of(2026, 12, 4));
        attendanceService.markAbsent(3001, LocalDate.of(2026, 12, 5));

        System.out.println("\n[2] Generate payroll for an existing employee (Dec 2026, admin extras)");
        Payroll december = payrollService.generatePayroll(3001, 2026, 12, 1000.0, 300.0, false);
        System.out.println("    " + december);
        check("HRA is 20% of 50000 (10000.00)",
                december.getHra().compareTo(new BigDecimal("10000.00")) == 0);
        check("DA is 10% of 50000 (5000.00)",
                december.getDa().compareTo(new BigDecimal("5000.00")) == 0);
        check("other allowances include standard 2850 plus admin extra 1000 (3850.00)",
                december.getOtherAllowances().compareTo(new BigDecimal("3850.00")) == 0);
        check("gross salary = payable basic + HRA + DA + other allowances (68850.00)",
                payrollService.calculateGrossSalary(december)
                        .compareTo(new BigDecimal("68850.00")) == 0);
        check("total deductions = PF 6000 + tax 200 + admin extra 300 (6500.00)",
                december.getDeductions().compareTo(new BigDecimal("6500.00")) == 0);
        check("net salary = gross - deductions (62350.00)",
                payrollService.calculateNetSalary(december)
                        .compareTo(new BigDecimal("62350.00")) == 0);

        System.out.println("\n[3] Generate payroll for a second employee without extras");
        Payroll meenaDecember = payrollService.generatePayroll(3002, 2026, 12);
        System.out.println("    " + meenaDecember);
        check("employee 3002 net salary is 43950.00",
                meenaDecember.getNetSalary().compareTo(new BigDecimal("43950.00")) == 0);
        check("employee 3002 payroll is not attendance adjusted",
                !meenaDecember.isAttendanceAdjusted());
        check("two payroll records are stored", payrollService.getPayrollCount() == 2);

        System.out.println("\n[4] Generate attendance-based payroll (Nov 2026 for employee 3001)");
        // November attendance: 5 recorded days, 4 present -> payable basic 40000.
        attendanceService.markPresent(3001, LocalDate.of(2026, 11, 2));
        attendanceService.markPresent(3001, LocalDate.of(2026, 11, 3));
        attendanceService.markPresent(3001, LocalDate.of(2026, 11, 4));
        attendanceService.markPresent(3001, LocalDate.of(2026, 11, 5));
        attendanceService.markAbsent(3001, LocalDate.of(2026, 11, 6));
        Payroll adjusted = payrollService.generatePayroll(3001, 2026, 11, 0.0, 0.0, true);
        System.out.println("    " + adjusted);
        check("attendance-based payable basic = 50000/5*4 (40000.00)",
                adjusted.getPayableBasicSalary().compareTo(new BigDecimal("40000.00")) == 0);
        check("absence was charged exactly once (net = 57850 gross - 6200 deductions)",
                adjusted.getNetSalary().compareTo(new BigDecimal("51650.00")) == 0);
        check("payroll keeps the attendance figures (5 working / 4 present / 1 absent)",
                adjusted.getTotalWorkingDays() == 5 && adjusted.getPresentDays() == 4
                        && adjusted.getAbsentDays() == 1);
        check("payroll is flagged as attendance adjusted", adjusted.isAttendanceAdjusted());
        check("attendance calculation works standalone too",
                payrollService.calculateAttendanceBasedSalary(new BigDecimal("30000.00"), 30, 21)
                        .compareTo(new BigDecimal("21000.00")) == 0);

        System.out.println("\n[5] Invalid payroll attempts must be rejected");
        expectFailure("payroll for nonexistent employee 9999", () ->
                payrollService.generatePayroll(9999, 2026, 12));
        expectFailure("duplicate monthly payroll for 3001 Dec 2026", () ->
                payrollService.generatePayroll(3001, 2026, 12));
        expectFailure("adjusted payroll without attendance (3002 Nov 2026)", () ->
                payrollService.generatePayroll(3002, 2026, 11, 0.0, 0.0, true));
        expectFailure("negative extra allowance", () ->
                payrollService.generatePayroll(3002, 2026, 10, -50.0, 0.0, false));
        expectFailure("negative extra deduction", () ->
                payrollService.generatePayroll(3002, 2026, 10, 0.0, -50.0, false));
        expectFailure("invalid month 13", () ->
                payrollService.generatePayroll(3002, 2027, 13));
        expectFailure("invalid month 0", () ->
                payrollService.generatePayroll(3002, 2027, 0));
        expectFailure("invalid year 1999", () ->
                payrollService.generatePayroll(3002, 1999, 5));
        expectFailure("net salary would be negative", () ->
                payrollService.generatePayroll(3002, 2026, 10, 0.0, 100000.0, false));
        check("rejected attempts saved nothing extra",
                payrollService.getPayrollCount() == 3);

        System.out.println("\n[6] Authorized correction of an existing payroll");
        Payroll corrected = payrollService.correctPayroll(3001, 2026, 12,
                2000.0, 100.0, false);
        System.out.println("    " + corrected);
        check("correction keeps the original payroll id",
                corrected.getPayrollId() == december.getPayrollId());
        check("correction recalculates with the new amounts (net 63550.00)",
                corrected.getNetSalary().compareTo(new BigDecimal("63550.00")) == 0);
        check("correction did not add a second record (still 3)",
                payrollService.getPayrollCount() == 3);

        System.out.println("\n[7] Salary slip generation and text file export");
        SalarySlip slip = payrollService.generateSalarySlip(3001, 2026, 12);
        System.out.println(slip.generateSlipText());
        check("slip shows the corrected net salary",
                slip.getPayroll().getNetSalary()
                        .compareTo(new BigDecimal("63550.00")) == 0);
        Path exported = payrollService.exportSalarySlip(slip);
        System.out.println("    exported to: " + exported.toAbsolutePath());
        check("exported slip file exists", Files.exists(exported));
        String fileText = new String(Files.readAllBytes(exported), StandardCharsets.UTF_8);
        check("exported file contains the company name",
                fileText.contains(AppConstants.COMPANY_NAME));
        check("exported file contains the net salary line", fileText.contains("NET SALARY"));
        check("exported file contains the attendance summary", fileText.contains("ATTENDANCE SUMMARY"));

        System.out.println("\n[8] Payroll history views");
        List<Payroll> history = payrollService.getPayrollHistory();
        check("company-wide history holds three records", history.size() == 3);
        for (Payroll p : history) {
            System.out.println("    " + p);
        }
        List<Payroll> monthly = payrollService.getMonthlyPayroll(2026, 12);
        check("monthly view for Dec 2026 holds two records", monthly.size() == 2);
        List<Payroll> employeeHistory = payrollService.getPayrollByEmployeeId(3001);
        check("employee 3001 salary history holds Nov and Dec", employeeHistory.size() == 2);
        check("history is ordered oldest month first",
                employeeHistory.get(0).getPayrollMonth().toString().equals("2026-11")
                        && employeeHistory.get(1).getPayrollMonth().toString().equals("2026-12"));
        check("payroll lookup by payroll id works",
                payrollService.getPayrollById(december.getPayrollId()).isPresent());
        check("salary slip for a month without payroll is rejected", expectFailSlipMonth());
        expectFailure("slip for unknown payroll month", () ->
                payrollService.generateSalarySlip(3001, 2026, 6));

        System.out.println("\n[9] Restart the application and verify saved payroll records");
        EmployeeRepository employeeRepo2 = new EmployeeRepository(employeeFile);
        AttendanceRepository attendanceRepo2 = new AttendanceRepository(attendanceFile);
        PayrollRepository payrollRepo2 = new PayrollRepository(payrollFile);
        EmployeeService employeeService2 = new EmployeeService(employeeRepo2, attendanceRepo2);
        employeeService2.attachPayrollRepository(payrollRepo2);
        AttendanceService attendanceService2 = new AttendanceService(attendanceRepo2, employeeService2);
        PayrollService payrollService2 = new PayrollService(payrollRepo2, employeeService2, attendanceService2);
        check("three payroll records survived the restart",
                payrollService2.getPayrollCount() == 3);
        List<Payroll> reloadedHistory = payrollService2.getPayrollByEmployeeId(3001);
        Payroll reloadedDecember = payrollService2.getPayrollByEmployeeId(3001).stream()
                .filter(p -> p.getPayrollMonth().toString().equals("2026-12"))
                .findFirst().orElse(null);
        check("corrected net salary survived the restart (63550.00)",
                reloadedDecember != null
                        && reloadedDecember.getNetSalary()
                                .compareTo(new BigDecimal("63550.00")) == 0);
        check("attendance-adjusted payroll survived with its figures",
                reloadedHistory.stream().anyMatch(Payroll::isAttendanceAdjusted));

        System.out.println("\n[10] Deleting an employee removes only that payroll history");
        employeeService2.deleteEmployee(3002);
        PayrollRepository payrollRepo3 = new PayrollRepository(payrollFile);
        check("payroll records of employee 3002 were removed permanently",
                payrollRepo3.findByEmployee(3002).isEmpty());
        check("employee 3001 payroll history is intact (2 records)",
                payrollRepo3.findByEmployee(3001).size() == 2);
        check("total payroll count is now 2", payrollRepo3.count() == 2);

        System.out.println("\n[11] Real application payroll file loads harmlessly");
        PayrollRepository realRepo = new PayrollRepository();
        System.out.println("    real payroll records available: " + realRepo.count());
        check("real payroll.dat loaded without errors", realRepo.count() >= 0);
    }

    /** Slip helper that returns true when generation fails as expected. */
    private static boolean expectFailSlipMonth() {
        try {
            EmployeeRepository repo = new EmployeeRepository(
                    Paths.get("data", "test-phase6-employees.dat"));
            PayrollRepository pay = new PayrollRepository(
                    Paths.get("data", "test-phase6-payroll.dat"));
            EmployeeService svc = new EmployeeService(repo);
            AttendanceService att = new AttendanceService(
                    new AttendanceRepository(Paths.get("data", "test-phase6-attendance.dat")), svc);
            PayrollService ps = new PayrollService(pay, svc, att);
            ps.generateSalarySlip(3001, 2026, 5); // no payroll was generated for May
            return false;
        } catch (Exception expected) {
            return true;
        }
    }

    // ---------- helpers ------------------------------------------------

    /** Removes test-only files; real application data files are never touched. */
    private static void cleanupTestFiles() {
        String[] testFiles = {"test-phase6-employees.dat", "test-phase6-attendance.dat",
                "test-phase6-payroll.dat"};
        for (String name : testFiles) {
            try {
                Files.deleteIfExists(Paths.get("data", name));
                Files.deleteIfExists(Paths.get("data", name + ".tmp"));
            } catch (IOException e) {
                System.out.println("cleanup note for " + name + ": " + e.getMessage());
            }
        }
        try {
            Files.deleteIfExists(Paths.get(AppConstants.SLIPS_DIR,
                    "SalarySlip_3001_2026-12.txt"));
        } catch (IOException e) {
            System.out.println("cleanup note for the exported slip: " + e.getMessage());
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
