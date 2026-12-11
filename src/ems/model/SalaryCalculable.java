package ems.model;

import java.math.BigDecimal;

/**
 * Interface (abstraction) for "anything that has salary parts".
 *
 * Both Employee ("what my planned monthly salary parts are") and Payroll
 * ("what was actually paid for month X") implement it. Calling code (services,
 * UI, demo programs) can treat them uniformly through this interface, which is
 * exactly what polymorphism is for.
 *
 * Since Phase 6 all monetary values are BigDecimal, so every implementing
 * method returns BigDecimal as well.
 */
public interface SalaryCalculable {

    BigDecimal calculateAllowances();

    BigDecimal calculateDeductions();

    /** Net = basic/payable salary + allowances - deductions. */
    BigDecimal calculateNetSalary();
}
