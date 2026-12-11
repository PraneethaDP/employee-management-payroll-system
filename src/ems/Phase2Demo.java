package ems;

import ems.model.Admin;
import ems.model.Attendance;
import ems.model.Department;
import ems.model.Employee;
import ems.model.Payroll;
import ems.model.SalaryCalculable;
import ems.model.SalarySlip;
import ems.util.EMSException;
import ems.util.SalaryCalculator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 2 test program (no GUI yet).
 *
 * It exercises every model class end to end: departments, employee creation,
 * validation failures, attendance marking, payroll calculation, salary slip
 * generation, login checks and polymorphic salary printing.
 *
 * Run with:  java -cp out ems.Phase2Demo
 */
public final class Phase2Demo {

    public static void main(String[] args) {
        try {
            demo();
        } catch (EMSException e) {
            System.out.println("Unexpected validation problem: " + e.getMessage());
        }

        // Validation must also reject bad input - checked separately on purpose.
        testBadInputIsRejected();

        System.out.println("PHASE 2 DEMO FINISHED SUCCESSFULLY.");
    }

    private static void demo() throws EMSException {
        System.out.println("== 1. Departments ==");
        Department hr = new Department(1, "HR", "Hiring, payroll policies and people care");
        Department it = new Department(2, "IT", "Development and infrastructure");
        System.out.println(hr);
        System.out.println(it);
        System.out.println("hr equals new HR object: " + hr.equals(new Department(9, "hr", "other")));

        System.out.println("\n== 2. Employee ==");
        Employee emp = new Employee(1001, "Ravi Kumar", 30,
                "Ravi.Kumar@company.com", "+919876543210",
                it, "Software Engineer", 50000.0, LocalDate.of(2023, 4, 10));
        System.out.println(emp);
        emp.setDesignation("Senior Software Engineer"); // update demonstration
        System.out.println("after update : " + emp);

        System.out.println("\n== 3. Admin ==");
        Admin admin = new Admin(1, "System Administrator",
                "admin@company.com", "+911234567890", "admin", "admin123");
        System.out.println(admin);
        System.out.println("admin login admin/admin123 : " + admin.authenticate("admin", "admin123"));
        System.out.println("admin login admin/wrong   : " + admin.authenticate("admin", "wrong"));
        System.out.println("employee login e1001/emp123 : " + emp.authenticate("e1001", "emp123"));

        System.out.println("\n== 4. Attendance ==");
        Attendance a1 = new Attendance(1, emp.getEmployeeId(), LocalDate.of(2026, 12, 1), Attendance.Status.PRESENT);
        Attendance a2 = new Attendance(2, emp.getEmployeeId(), LocalDate.of(2026, 12, 2), Attendance.Status.ABSENT);
        Attendance a3 = new Attendance(3, emp.getEmployeeId(), LocalDate.of(2026, 12, 3), Attendance.Status.PRESENT);
        a3.setStatus(Attendance.Status.ABSENT); // correction of a wrongly marked day
        List<Attendance> month = new ArrayList<>();
        month.add(a1);
        month.add(a2);
        month.add(a3);
        for (Attendance a : month) {
            System.out.println(a);
        }
        long present = month.stream().filter(Attendance::isPresent).count();
        long workingDays = month.size();
        System.out.println("recorded days: " + workingDays + ", present: " + present
                + ", absent: " + (workingDays - present));

        System.out.println("\n== 5. Payroll calculation (Gross - Deductions = Net, BigDecimal) ==");
        BigDecimal basic = emp.basicSalaryAsMoney();
        BigDecimal hra = SalaryCalculator.calculateHra(basic);
        BigDecimal da = SalaryCalculator.calculateDa(basic);
        BigDecimal otherAllowances = SalaryCalculator.standardOtherAllowances();
        BigDecimal deductions = SalaryCalculator.standardDeductions(basic);
        Payroll payroll = new Payroll(1, emp.getEmployeeId(), YearMonth.of(2026, 12),
                basic, hra, da, otherAllowances, deductions,
                false, 0, 0, 0);
        System.out.println(payroll);
        BigDecimal expectedNet = payroll.getGrossSalary().subtract(payroll.getDeductions());
        System.out.println("formula check: gross " + payroll.getGrossSalary().toPlainString()
                + " - deductions " + payroll.getDeductions().toPlainString()
                + " = net " + payroll.getNetSalary().toPlainString()
                + " (matches: " + (payroll.getNetSalary().compareTo(expectedNet) == 0) + ")");

        System.out.println("\n== 6. Salary slip ==");
        SalarySlip slip = new SalarySlip(emp, payroll);
        System.out.println(slip.generateSlipText());

        System.out.println("== 7. Polymorphism: same loop, two implementations ==");
        List<SalaryCalculable> calculables = new ArrayList<>();
        calculables.add(emp);     // planned salary parts of the employee
        calculables.add(payroll); // frozen parts of this month's payroll
        for (SalaryCalculable c : calculables) {
            System.out.printf("%-20s allow=%12s deduct=%12s net=%12s%n",
                    c.getClass().getSimpleName(),
                    c.calculateAllowances().toPlainString(),
                    c.calculateDeductions().toPlainString(),
                    c.calculateNetSalary().toPlainString());
        }
    }

    /** Invalid data must throw EMSException - never silently corrupt a record. */
    private static void testBadInputIsRejected() {
        expectFailure("empty name", () -> new Employee(1002, "  ", 30,
                "a@b.com", "+919876543210", new Department(2, "IT", "dev"),
                "Tester", 30000, LocalDate.of(2024, 1, 1)));
        expectFailure("bad email", () -> new Employee(1003, "Anita", 28,
                "not-an-email", "+919876543210", new Department(2, "IT", "dev"),
                "Tester", 30000, LocalDate.of(2024, 1, 1)));
        expectFailure("age 15", () -> new Employee(1004, "Anita", 15,
                "a@b.com", "+919876543210", new Department(2, "IT", "dev"),
                "Tester", 30000, LocalDate.of(2024, 1, 1)));
        expectFailure("negative salary", () -> new Employee(1005, "Anita", 28,
                "a@b.com", "+919876543210", new Department(2, "IT", "dev"),
                "Tester", -1, LocalDate.of(2024, 1, 1)));
        expectFailure("missing department", () -> new Employee(1006, "Anita", 28,
                "a@b.com", "+919876543210", null,
                "Tester", 30000, LocalDate.of(2024, 1, 1)));
    }

    private static void expectFailure(String caseName, CodeThatCanFail code) {
        try {
            code.run();
            System.out.println("VALIDATION TEST FAILED - accepted invalid input: " + caseName);
        } catch (EMSException expected) {
            System.out.println("rejected as expected (" + caseName + "): " + expected.getMessage());
        }
    }

    @FunctionalInterface
    private interface CodeThatCanFail {
        void run() throws EMSException;
    }
}
