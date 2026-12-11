package ems.model;

import ems.util.AppConstants;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * The printable result of a payroll calculation (model class, Phase 6).
 *
 * A SalarySlip binds an Employee (its details are printed on the slip) together
 * with the Payroll figures of one month. generateSlipText() produces the full
 * professional slip as plain text; the PayrollService exports exactly that text
 * into a .txt file, so console output and saved file are always identical.
 */
public class SalarySlip implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Employee employee;
    private final Payroll payroll;
    private final YearMonth salaryMonth;
    private final LocalDate generatedOn;

    public SalarySlip(Employee employee, Payroll payroll) {
        this(employee, payroll, LocalDate.now());
    }

    /** Test-friendly constructor with a fixed generation date. */
    public SalarySlip(Employee employee, Payroll payroll, LocalDate generatedOn) {
        if (employee == null || payroll == null) {
            throw new IllegalArgumentException("Salary slip needs an employee and a payroll record.");
        }
        this.employee = employee;
        this.payroll = payroll;
        this.salaryMonth = payroll.getPayrollMonth();
        this.generatedOn = generatedOn;
    }

    public Employee getEmployee() {
        return employee;
    }

    public Payroll getPayroll() {
        return payroll;
    }

    public YearMonth getSalaryMonth() {
        return salaryMonth;
    }

    public LocalDate getGeneratedOn() {
        return generatedOn;
    }

    /** Builds the complete salary slip text (BigDecimal values, aligned columns). */
    public String generateSlipText() {
        StringBuilder sb = new StringBuilder();
        sb.append("=====================================================================\n");
        sb.append("                     ").append(AppConstants.COMPANY_NAME).append("\n");
        sb.append("                        MONTHLY SALARY SLIP\n");
        sb.append("=====================================================================\n");
        sb.append(String.format("Generated On : %s%n", generatedOn));
        sb.append(String.format("Salary Month : %s%n", salaryMonth));
        sb.append("---------------------------------------------------------------------\n");
        sb.append(String.format("Employee ID  : %d%n", employee.getEmployeeId()));
        sb.append(String.format("Name         : %s%n", employee.getName()));
        sb.append(String.format("Department   : %s%n", employee.getDepartmentName()));
        sb.append(String.format("Designation  : %s%n", employee.getDesignation()));
        sb.append(String.format("Joining Date : %s%n", employee.getJoiningDate()));
        sb.append("---------------------------------------------------------------------\n");
        sb.append("SALARY COMPONENTS\n");
        line(sb, "Basic Salary", payroll.getBasicSalary());
        line(sb, "Payable Basic", payroll.getPayableBasicSalary());
        line(sb, "HRA (20%)", payroll.getHra());
        line(sb, "DA (10%)", payroll.getDa());
        line(sb, "Other Allow.", payroll.getOtherAllowances());
        line(sb, "Gross Salary", payroll.getGrossSalary());
        line(sb, "Deductions", payroll.getDeductions());
        sb.append("---------------------------------------------------------------------\n");
        sb.append(String.format("NET SALARY    : %15s%n", payroll.getNetSalary().toPlainString()));
        sb.append("---------------------------------------------------------------------\n");
        sb.append("ATTENDANCE SUMMARY\n");
        sb.append(String.format("Working days : %15d%n", payroll.getTotalWorkingDays()));
        sb.append(String.format("Present days : %15d%n", payroll.getPresentDays()));
        sb.append(String.format("Absent days  : %15d%n", payroll.getAbsentDays()));
        sb.append(String.format("Adjusted     : %15s%n", payroll.isAttendanceAdjusted() ? "YES" : "NO"));
        sb.append("=====================================================================");
        return sb.toString();
    }

    private static void line(StringBuilder sb, String label, BigDecimal value) {
        sb.append(String.format("%-13s : %15s%n", label, value.toPlainString()));
    }

    /** Printing a slip object directly prints the formatted slip (method overriding). */
    @Override
    public String toString() {
        return generateSlipText();
    }
}
