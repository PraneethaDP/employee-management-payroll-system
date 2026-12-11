package ems.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Company salary rules, in one place, calculated with BigDecimal (Phase 6).
 *
 * Percentages and fixed amounts are BigDecimal constants, so money is never
 * handled as double: BigDecimal has exact decimal arithmetic and therefore no
 * 0.0100000000001-style rounding surprises. Every public method rounds its
 * result to two decimal places with HALF_UP, the usual accounting rule.
 *
 * Policy:
 *   HRA = 20% of basic
 *   DA  = 10% of basic
 *   standard other allowances = travel + medical
 *   deductions = provident fund (12% of basic) + professional tax
 * The administrator may ADD extra allowances and extra deductions on top of
 * these when generating a payroll; those extras are validated and added by the
 * PayrollService, never hard-coded here.
 */
public final class SalaryCalculator {

    public static final BigDecimal HRA_RATE = new BigDecimal("0.20");
    public static final BigDecimal DA_RATE = new BigDecimal("0.10");
    public static final BigDecimal PF_RATE = new BigDecimal("0.12");

    public static final BigDecimal TRAVEL_ALLOWANCE = new BigDecimal("1600.00");
    public static final BigDecimal MEDICAL_ALLOWANCE = new BigDecimal("1250.00");
    public static final BigDecimal PROFESSIONAL_TAX = new BigDecimal("200.00");

    private SalaryCalculator() {
        // Utility class: static policy only.
    }

    public static BigDecimal calculateHra(BigDecimal basicSalary) {
        return round(basicSalary.multiply(HRA_RATE));
    }

    public static BigDecimal calculateDa(BigDecimal basicSalary) {
        return round(basicSalary.multiply(DA_RATE));
    }

    /** Fixed allowances every employee receives (travel + medical). */
    public static BigDecimal standardOtherAllowances() {
        return TRAVEL_ALLOWANCE.add(MEDICAL_ALLOWANCE).setScale(2, RoundingMode.HALF_UP);
    }

    /** Provident fund: 12% of the basic salary. */
    public static BigDecimal calculatePf(BigDecimal basicSalary) {
        return round(basicSalary.multiply(PF_RATE));
    }

    /** Standard deductions before any administrator-entered extra deductions. */
    public static BigDecimal standardDeductions(BigDecimal basicSalary) {
        return calculatePf(basicSalary).add(PROFESSIONAL_TAX)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Money always ends with exactly two decimals. */
    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
