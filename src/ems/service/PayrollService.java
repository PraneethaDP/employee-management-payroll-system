package ems.service;

import ems.model.AttendanceSummary;
import ems.model.Employee;
import ems.model.Payroll;
import ems.model.SalarySlip;
import ems.repository.PayrollRepository;
import ems.util.AppConstants;
import ems.util.EMSException;
import ems.util.SalaryCalculator;
import ems.util.ValidationUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * Business logic for payroll management (service layer, Phase 6).
 *
 * All money is computed with BigDecimal (two decimals, HALF_UP), so no
 * floating-point rounding error can reach a salary or a slip. The service is
 * the only class the payroll screens will call; it pulls employee data from
 * EmployeeService and attendance statistics from AttendanceService instead of
 * asking the user for any of it again.
 *
 * Salary policy (mirrors util.SalaryCalculator):
 *   HRA  = 20% of basic          DA = 10% of basic
 *   other allowances = travel + medical + administrator-entered extra
 *   deductions = PF (12% of basic) + professional tax + admin-entered extra
 *   gross = payable basic + HRA + DA + other allowances
 *   net   = gross - deductions
 *
 * Attendance-based adjustment (optional per payroll run):
 *   payable basic = basic / totalWorkingDays * presentDays.
 * When it is off, the full basic salary is paid and the absence appears on the
 * slip as information only - the same absence can never be charged twice.
 */
public class PayrollService {

    private final PayrollRepository repository;
    private final EmployeeService employees;
    private final AttendanceService attendance;

    public PayrollService(PayrollRepository repository,
                          EmployeeService employees,
                          AttendanceService attendance) {
        this.repository = repository;
        this.employees = employees;
        this.attendance = attendance;
    }

    // ---------- generation ----------

    /** Generates a payroll without extra administrator amounts. */
    public Payroll generatePayroll(int employeeId, int year, int month)
            throws EMSException {
        return generatePayroll(employeeId, year, month, 0.0, 0.0, false);
    }

    /**
     * Generates and permanently saves one monthly payroll.
     *
     * extraAllowance / extraDeduction are the administrator-entered amounts on
     * top of the standard policy. attendanceAdjusted selects the optional
     * attendance-based basic salary calculation.
     */
    public Payroll generatePayroll(int employeeId,
                                   int year,
                                   int month,
                                   double extraAllowance,
                                   double extraDeduction,
                                   boolean attendanceAdjusted) throws EMSException {
        requireAbsentMonth(employeeId, year, month); // duplicate monthly payroll guard
        Payroll built = buildPayroll(repository.nextPayrollId(), employeeId, year, month,
                extraAllowance, extraDeduction, attendanceAdjusted);
        repository.save(built);
        return built;
    }

    /**
     * Authorized correction of an already generated payroll: the record is
     * rebuilt with new amounts and replaces the stored one under the SAME
     * payroll id and employee+month key.
     */
    public Payroll correctPayroll(int employeeId, int year, int month,
                                 double extraAllowance, double extraDeduction,
                                 boolean attendanceAdjusted) throws EMSException {
        Payroll existing = requireExistingMonth(employeeId, year, month);
        Payroll rebuilt = buildPayroll(existing.getPayrollId(), employeeId, year, month,
                extraAllowance, extraDeduction, attendanceAdjusted);
        repository.update(rebuilt);
        return rebuilt;
    }

    /** Shared builder for generation and correction: validation + all math. */
    private Payroll buildPayroll(int payrollId, int employeeId, int year, int month,
                                double extraAllowance, double extraDeduction,
                                boolean attendanceAdjusted) throws EMSException {
        Employee employee = employees.getEmployeeById(employeeId); // must exist
        YearMonth payrollMonth = requireValidMonth(year, month);

        BigDecimal basic = employee.basicSalaryAsMoney();
        if (basic.signum() <= 0) {
            throw new EMSException("Basic salary must be a positive number for employee "
                    + employeeId + ".");
        }
        BigDecimal extraAllowances = toMoney(extraAllowance, "Allowances");
        BigDecimal extraDeductions = toMoney(extraDeduction, "Deductions");

        BigDecimal hra = SalaryCalculator.calculateHra(basic);
        BigDecimal da = SalaryCalculator.calculateDa(basic);
        BigDecimal otherAllowances = SalaryCalculator.standardOtherAllowances().add(extraAllowances)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal deductions = SalaryCalculator.standardDeductions(basic).add(extraDeductions)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        // Attendance of exactly this employee and exactly this month.
        AttendanceSummary summary = attendance.getAttendanceSummary(employeeId, payrollMonth);
        int workingDays = summary.getRecordedDays();
        int presentDays = summary.getPresentDays();
        int absentDays = summary.getAbsentDays();

        if (attendanceAdjusted && workingDays == 0) {
            throw new EMSException("Attendance-based payroll needs marked attendance for employee "
                    + employeeId + " in " + payrollMonth + " (none recorded).");
        }
        BigDecimal payableBasic = attendanceAdjusted
                ? calculateAttendanceBasedSalary(basic, workingDays, presentDays)
                : basic;

        Payroll payroll = new Payroll(payrollId, employeeId, payrollMonth, basic,
                hra, da, otherAllowances, deductions, attendanceAdjusted,
                workingDays, presentDays, absentDays);

        if (payroll.getNetSalary().signum() < 0) {
            throw new EMSException("Net salary must not be negative (" +
                    payroll.getNetSalary().toPlainString()
                    + "). Please reduce the deductions for employee " + employeeId + ".");
        }
        return payroll;
    }

    // ---------- calculations (all BigDecimal) ----------

    /** Gross = payable basic + HRA + DA + other allowances. */
    public BigDecimal calculateGrossSalary(Payroll payroll) {
        requirePayroll(payroll);
        return payroll.getGrossSalary();
    }

    /** Net = gross salary - total deductions. */
    public BigDecimal calculateNetSalary(Payroll payroll) {
        requirePayroll(payroll);
        return payroll.getNetSalary();
    }

    /** Payable basic = basic / totalWorkingDays * presentDays, rounded to 2 decimals. */
    public BigDecimal calculateAttendanceBasedSalary(BigDecimal basicSalary,
                                                    int totalWorkingDays,
                                                    int presentDays) throws EMSException {
        if (basicSalary == null || basicSalary.signum() <= 0) {
            throw new EMSException("Basic salary must be positive for the attendance calculation.");
        }
        if (totalWorkingDays <= 0) {
            throw new EMSException("Total working days must be greater than zero (got "
                    + totalWorkingDays + ").");
        }
        if (presentDays < 0 || presentDays > totalWorkingDays) {
            throw new EMSException("Present days must be between 0 and the working days (got "
                    + presentDays + " of " + totalWorkingDays + ").");
        }
        return SalaryCalculator.round(basicSalary
                .multiply(BigDecimal.valueOf(presentDays))
                .divide(BigDecimal.valueOf(totalWorkingDays), 6, java.math.RoundingMode.HALF_UP));
    }

    // ---------- history ----------

    /** Salary history of one employee, oldest month first. */
    public List<Payroll> getPayrollByEmployeeId(int employeeId) {
        return repository.findByEmployee(employeeId);
    }

    /** Finds one payroll record by its payroll id. */
    public Optional<Payroll> getPayrollById(int payrollId) {
        return repository.findByPayrollId(payrollId);
    }

    /** Every payroll record of one month across all employees. */
    public List<Payroll> getMonthlyPayroll(int year, int month) throws EMSException {
        YearMonth payrollMonth = requireValidMonth(year, month);
        return repository.findByMonth(payrollMonth);
    }

    /** Complete payroll history of the company, ordered by employee and month. */
    public List<Payroll> getPayrollHistory() {
        return repository.allSortedForHistory();
    }

    public int getPayrollCount() {
        return repository.count();
    }

    // ---------- salary slips ----------

    /** Builds the salary slip of an already generated employee+month payroll. */
    public SalarySlip generateSalarySlip(int employeeId, int year, int month) throws EMSException {
        Payroll payroll = requireExistingMonth(employeeId, year, month);
        Employee employee = employees.getEmployeeById(employeeId);
        return new SalarySlip(employee, payroll);
    }

    /**
     * Exports the slip text as slips/SalarySlip_<employeeId>_<yyyy-MM>.txt
     * using plain Java file handling. Returns the written file path.
     */
    public Path exportSalarySlip(SalarySlip slip) throws EMSException {
        if (slip == null) {
            throw new EMSException("A salary slip must be generated before exporting it.");
        }
        String fileName = "SalarySlip_" + slip.getEmployee().getEmployeeId() + "_"
                + slip.getSalaryMonth() + ".txt";
        Path file = Paths.get(AppConstants.SLIPS_DIR, fileName);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, slip.generateSlipText().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new EMSException("Could not export the salary slip to '" + file + "': "
                    + e.getMessage(), e);
        }
        return file;
    }

    /** Convenience combination: builds the slip and exports it in one call. */
    public Path exportSalarySlip(int employeeId, int year, int month) throws EMSException {
        return exportSalarySlip(generateSalarySlip(employeeId, year, month));
    }

    // ---------- validation helpers ----------

    private static YearMonth requireValidMonth(int year, int month) throws EMSException {
        if (month < 1 || month > 12) {
            throw new EMSException("Payroll month must be between 1 and 12 (got " + month + ").");
        }
        int currentYear = java.time.LocalDate.now().getYear();
        if (year < 2000 || year > currentYear + 1) {
            throw new EMSException("Payroll year looks invalid (got " + year
                    + ", allowed 2000 to " + (currentYear + 1) + ").");
        }
        return YearMonth.of(year, month);
    }

    private void requireAbsentMonth(int employeeId, int year, int month) throws EMSException {
        YearMonth payrollMonth = requireValidMonth(year, month);
        if (repository.existsForMonth(employeeId, payrollMonth)) {
            throw new EMSException("Payroll for employee " + employeeId
                    + " was already generated for " + payrollMonth
                    + ". Use a payroll correction instead of generating it twice.");
        }
    }

    private Payroll requireExistingMonth(int employeeId, int year, int month) throws EMSException {
        YearMonth payrollMonth = requireValidMonth(year, month);
        return repository.findByEmployeeAndMonth(employeeId, payrollMonth)
                .orElseThrow(() -> new EMSException("No payroll record exists for employee "
                        + employeeId + " and month " + payrollMonth + "."));
    }

    private static BigDecimal toMoney(double amount, String fieldName) throws EMSException {
        ValidationUtil.requireNotNegative(amount, fieldName);
        return BigDecimal.valueOf(amount).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private static void requirePayroll(Payroll payroll) {
        if (payroll == null) {
            throw new IllegalArgumentException("A payroll record is required for this calculation.");
        }
    }
}
