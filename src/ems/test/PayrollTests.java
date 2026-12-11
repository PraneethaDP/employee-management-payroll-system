package ems.test;

import ems.model.Payroll;
import ems.model.SalarySlip;
import ems.ui.AppContext;
import ems.util.AppConstants;
import ems.util.EMSException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Payroll tests (Phase 9). Every financial figure is compared as an exact
 * BigDecimal literal (basic 50000 -> HRA 10000, DA 5000, other 2850,
 * deductions 6200, gross 67850, net 61650).
 */
public final class PayrollTests {

    private PayrollTests() {
    }

    public static void run(TestRecorder r) throws EMSException {
        System.out.println("\n== MODULE: PAYROLL ==");
        AppContext app = AppContext.forTests("t9pay");
        ems.model.Department it = app.departments().byName("IT");
        YearMonth month = YearMonth.from(LocalDate.now());

        ems.model.Employee employee = app.employees().addEmployee("Ravi Kumar", 30,
                "ravi.k@company.com", "+919876543210", it,
                "Software Engineer", 50000, LocalDate.of(2023, 4, 10));
        int id = employee.getEmployeeId();

        // Two present days of three recorded for the adjusted case later.
        LocalDate today = LocalDate.now();
        app.attendance().markPresent(id, today);
        app.attendance().markPresent(id, today.minusDays(1));
        app.attendance().markAbsent(id, today.minusDays(2));

        Payroll payroll = app.payroll().generatePayroll(id, month.getYear(), month.getMonthValue());
        r.check("TC-PAY-01", "Payroll", "Generate payroll for an existing employee",
                "Payroll stored for the current month",
                app.payroll().getPayrollCount() == 1);

        r.expectFail("TC-PAY-02", "Payroll", "Generate payroll for a nonexistent employee",
                "EMSException: No employee found ...",
                () -> app.payroll().generatePayroll(9999, month.getYear(), month.getMonthValue()));

        r.check("TC-PAY-03", "Payroll", "HRA equals 20% of basic (BigDecimal)",
                "10000.00 exactly",
                payroll.getHra().compareTo(new BigDecimal("10000.00")) == 0);

        r.check("TC-PAY-04", "Payroll", "DA equals 10% of basic (BigDecimal)",
                "5000.00 exactly",
                payroll.getDa().compareTo(new BigDecimal("5000.00")) == 0);

        r.check("TC-PAY-05", "Payroll", "Gross salary calculation (BigDecimal)",
                "67850.00 exactly",
                payroll.getGrossSalary().compareTo(new BigDecimal("67850.00")) == 0);

        r.check("TC-PAY-06", "Payroll", "Net salary calculation (BigDecimal)",
                "61650.00 exactly",
                payroll.getNetSalary().compareTo(new BigDecimal("61650.00")) == 0);

        r.expectFail("TC-PAY-07", "Payroll", "Negative extra deductions rejected",
                "EMSException: Deductions must not be negative",
                () -> app.payroll().generatePayroll(id, month.getYear(), 2,
                        0.0, -10.0, false));

        r.expectFail("TC-PAY-08", "Payroll", "Negative extra allowances rejected",
                "EMSException: Allowances must not be negative",
                () -> app.payroll().generatePayroll(id, month.getYear(), 3,
                        -10.0, 0.0, false));

        r.expectFail("TC-PAY-09", "Payroll", "Duplicate monthly payroll prevented",
                "EMSException: already generated ...",
                () -> app.payroll().generatePayroll(id, month.getYear(), month.getMonthValue()));

        SalarySlip slip = app.payroll().generateSalarySlip(id,
                month.getYear(), month.getMonthValue());
        String text = slip.generateSlipText();
        r.check("TC-PAY-10", "Payroll", "Salary slip generation",
                "Slip contains company, employee, net salary and attendance",
                text.contains(AppConstants.COMPANY_NAME)
                        && text.contains("Ravi Kumar")
                        && text.contains("61650.00")
                        && text.contains("ATTENDANCE SUMMARY"));

        Path exported = app.payroll().exportSalarySlip(slip);
        boolean fileHasNet = false;
        try {
            fileHasNet = new String(Files.readAllBytes(exported),
                    StandardCharsets.UTF_8).contains("61650.00");
        } catch (java.io.IOException e) {
            fileHasNet = false;
        }
        r.check("TC-PAY-11", "Payroll", "Salary slip export to .txt file",
                "File exists and contains the net salary",
                Files.exists(exported) && fileHasNet);

        r.check("TC-PAY-12", "Payroll", "Payroll history views",
                "History, monthly view and per-employee view agree",
                app.payroll().getPayrollHistory().size() == 1
                        && app.payroll().getMonthlyPayroll(month.getYear(),
                                month.getMonthValue()).size() == 1
                        && app.payroll().getPayrollByEmployeeId(id).size() == 1);

        // Attendance-based payroll for another month with marked attendance.
        YearMonth previous = month.minusMonths(1);
        LocalDate markBase = LocalDate.of(previous.getYear(), previous.getMonthValue(), 4);
        for (int day = 0; day < 3; day++) {
            app.attendance().markAttendance(id, markBase.plusDays(day),
                    day == 2 ? ems.model.Attendance.Status.ABSENT
                            : ems.model.Attendance.Status.PRESENT);
        }
        Payroll adjusted = app.payroll().generatePayroll(id, previous.getYear(),
                previous.getMonthValue(), 0.0, 0.0, true);
        r.check("TC-PAY-13", "Payroll",
                "Attendance-based payable basic (BigDecimal)",
                "33333.33 exactly (2 present of 3 recorded days)",
                adjusted.getPayableBasicSalary()
                        .compareTo(new BigDecimal("33333.33")) == 0);

        r.check("TC-PAY-14", "Payroll",
                "Adjusted net equals gross minus deductions exactly",
                "compareTo(...) == 0",
                adjusted.getNetSalary().compareTo(
                        adjusted.getGrossSalary().subtract(adjusted.getDeductions())) == 0);

        AppContext restarted = AppContext.forTests("t9pay");
        r.check("TC-PAY-15", "Payroll", "Payroll persists after restart",
                "Both records reload with identical net salaries",
                restarted.payroll().getPayrollHistory().size() == 2
                        && restarted.payroll().getPayrollByEmployeeId(id).stream()
                                .anyMatch(p -> p.getNetSalary()
                                        .compareTo(new BigDecimal("61650.00")) == 0));

        TestRecorder.cleanupTag("t9pay");
        try {
            Files.deleteIfExists(exported);
        } catch (java.io.IOException e) {
            System.out.println("cleanup note for the exported slip: " + e.getMessage());
        }
    }
}
