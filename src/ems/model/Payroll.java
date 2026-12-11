package ems.model;

import ems.util.SalaryCalculator;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * One calculated monthly payroll for one employee (model class, Phase 6).
 *
 * It stores every component that appears on the salary slip:
 *   basic salary, HRA, DA, other allowances, gross salary, total deductions,
 *   net salary, and the attendance figures used when an attendance-based
 *   adjustment was applied.
 *
 * Formulas (kept in one place, computed once in the constructor):
 *   payable basic = attendance adjusted ? basic / totalWorkingDays * presentDays
 *                                          : basic
 *   gross salary = payable basic + HRA + DA + other allowances
 *   net salary   = gross salary - total deductions
 *
 * A single absence is therefore never counted twice: the adjustment shrinks
 * the payable basic salary, while deductions are subtracted exactly once from
 * the gross salary.
 *
 * Payroll implements SalaryCalculable, exactly like Employee, so demo and
 * service code can loop over the interface (polymorphism). The constructor
 * takes already computed BigDecimal components, which keeps this record frozen
 * even if the salary policy changes later - a saved slip must stay stable.
 */
public class Payroll implements SalaryCalculable, Serializable {

    private static final long serialVersionUID = 1L;

    private final int payrollId;
    private final int employeeId;
    private final YearMonth payrollMonth;

    private final BigDecimal basicSalary;
    private final BigDecimal hra;
    private final BigDecimal da;
    private final BigDecimal otherAllowances;
    private final BigDecimal deductions;

    private final boolean attendanceAdjusted;
    private final int totalWorkingDays;   // attendance days recorded for the month
    private final int presentDays;
    private final int absentDays;

    private final BigDecimal payableBasicSalary;
    private final BigDecimal grossSalary;
    private final BigDecimal netSalary;

    public Payroll(int payrollId,
                   int employeeId,
                   YearMonth payrollMonth,
                   BigDecimal basicSalary,
                   BigDecimal hra,
                   BigDecimal da,
                   BigDecimal otherAllowances,
                   BigDecimal deductions,
                   boolean attendanceAdjusted,
                   int totalWorkingDays,
                   int presentDays,
                   int absentDays) {
        this.payrollId = payrollId;
        this.employeeId = employeeId;
        this.payrollMonth = payrollMonth;
        this.basicSalary = money(basicSalary);
        this.hra = money(hra);
        this.da = money(da);
        this.otherAllowances = money(otherAllowances);
        this.deductions = money(deductions);
        this.attendanceAdjusted = attendanceAdjusted;
        this.totalWorkingDays = totalWorkingDays;
        this.presentDays = presentDays;
        this.absentDays = absentDays;

        this.payableBasicSalary = attendanceAdjusted
                ? SalaryCalculator.round(this.basicSalary
                        .multiply(BigDecimal.valueOf(presentDays))
                        .divide(BigDecimal.valueOf(totalWorkingDays), 6, java.math.RoundingMode.HALF_UP))
                : this.basicSalary;

        this.grossSalary = SalaryCalculator.round(payableBasicSalary
                .add(this.hra).add(this.da).add(this.otherAllowances));

        this.netSalary = SalaryCalculator.round(this.grossSalary.subtract(this.deductions));
    }

    private static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    // ---------- getters ----------

    public int getPayrollId() {
        return payrollId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public YearMonth getPayrollMonth() {
        return payrollMonth;
    }

    public BigDecimal getBasicSalary() {
        return basicSalary;
    }

    public BigDecimal getHra() {
        return hra;
    }

    public BigDecimal getDa() {
        return da;
    }

    public BigDecimal getOtherAllowances() {
        return otherAllowances;
    }

    public BigDecimal getDeductions() {
        return deductions;
    }

    public boolean isAttendanceAdjusted() {
        return attendanceAdjusted;
    }

    public int getTotalWorkingDays() {
        return totalWorkingDays;
    }

    public int getPresentDays() {
        return presentDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    /** The basic salary that actually enters the gross salary. */
    public BigDecimal getPayableBasicSalary() {
        return payableBasicSalary;
    }

    public BigDecimal getGrossSalary() {
        return grossSalary;
    }

    public BigDecimal getNetSalary() {
        return netSalary;
    }

    // ---------- SalaryCalculable ----------

    @Override
    public BigDecimal calculateAllowances() {
        return hra.add(da).add(otherAllowances).setScale(2);
    }

    @Override
    public BigDecimal calculateDeductions() {
        return deductions;
    }

    @Override
    public BigDecimal calculateNetSalary() {
        return netSalary;
    }

    @Override
    public String toString() {
        return "PAYROLL #" + payrollId + " | employee " + employeeId
                + " | " + payrollMonth
                + " | basic " + basicSalary.toPlainString()
                + " (payable " + payableBasicSalary.toPlainString()
                + (attendanceAdjusted ? ", attendance adjusted " + presentDays + "/" + totalWorkingDays + " days"
                        : "")
                + ") | HRA " + hra.toPlainString()
                + " | DA " + da.toPlainString()
                + " | other " + otherAllowances.toPlainString()
                + " | gross " + grossSalary.toPlainString()
                + " | deductions " + deductions.toPlainString()
                + " | NET " + netSalary.toPlainString();
    }
}
