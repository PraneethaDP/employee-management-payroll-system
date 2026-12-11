package ems.model;

import ems.util.EMSException;
import ems.util.SalaryCalculator;
import ems.util.ValidationUtil;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * The central model class of the application.
 *
 * Inheritance: an Employee IS-A Person, so name/e-mail/phone and their
 * validation come from the parent class.
 * Interfaces: it is SalaryCalculable (its planned monthly salary parts) and
 * Authenticatable (employees can log in with linked credentials).
 * Encapsulation: every field is private and reachable only through getters and
 * validating setters, so no code can put "abc" into an age or a negative salary.
 */
public final class Employee extends Person implements SalaryCalculable, Authenticatable, Serializable {

    private static final long serialVersionUID = 1L;

    private final int employeeId;      // never changes: payroll and attendance refer to it
    private int age;
    private Department department;
    private String designation;
    private double basicSalary;
    private final LocalDate joiningDate;

    // Login credentials for the employee role.
    private String username;
    private String password;

    public Employee(int employeeId,
                    String name,
                    int age,
                    String email,
                    String phone,
                    Department department,
                    String designation,
                    double basicSalary,
                    LocalDate joiningDate) throws EMSException {
        super(name, email, phone);
        this.employeeId = ValidationUtil.requireRange(employeeId, 1, 999999, "Employee ID");
        setAge(age);
        setDepartment(department);
        setDesignation(designation);
        setBasicSalary(basicSalary);
        this.joiningDate = ValidationUtil.requireValidJoiningDate(joiningDate);
        this.username = "e" + employeeId;   // default login name, e.g. e1001
        this.password = "emp123";           // changed by the employee after first login
    }

    // ---------- getters ----------

    public int getEmployeeId() {
        return employeeId;
    }

    public int getAge() {
        return age;
    }

    public Department getDepartment() {
        return department;
    }

    public String getDepartmentName() {
        return department == null ? "-" : department.getName();
    }

    public String getDesignation() {
        return designation;
    }

    public double getBasicSalary() {
        return basicSalary;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    // ---------- validating setters ----------

    public final void setAge(int age) throws EMSException {
        this.age = ValidationUtil.requireRange(age, 18, 65, "Age");
    }

    public final void setDepartment(Department department) throws EMSException {
        this.department = ValidationUtil.requireNotNull(department, "Department");
    }

    public final void setDesignation(String designation) throws EMSException {
        this.designation = ValidationUtil.requireText(designation, "Designation");
    }

    public final void setBasicSalary(double basicSalary) throws EMSException {
        this.basicSalary = ValidationUtil.requirePositive(basicSalary, "Basic salary");
    }

    // ---------- SalaryCalculable (planned monthly salary parts, BigDecimal) ----------

    /** The basic salary as exact money; all salary math starts from here. */
    public BigDecimal basicSalaryAsMoney() {
        return BigDecimal.valueOf(basicSalary).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculateAllowances() {
        BigDecimal basic = basicSalaryAsMoney();
        return SalaryCalculator.calculateHra(basic)
                .add(SalaryCalculator.calculateDa(basic))
                .add(SalaryCalculator.standardOtherAllowances())
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculateDeductions() {
        return SalaryCalculator.standardDeductions(basicSalaryAsMoney());
    }

    @Override
    public BigDecimal calculateNetSalary() {
        return basicSalaryAsMoney()
                .add(calculateAllowances())
                .subtract(calculateDeductions())
                .setScale(2, RoundingMode.HALF_UP);
    }

    // ---------- Authenticatable (employee login) ----------

    @Override
    public String getUsername() {
        return username;
    }

    public final void setUsername(String username) throws EMSException {
        this.username = ValidationUtil.requireText(username, "Username");
    }

    public final void setPassword(String password) throws EMSException {
        this.password = ValidationUtil.requireText(password, "Password");
    }

    @Override
    public boolean authenticate(String username, String password) {
        return this.username.equals(username) && this.password.equals(password);
    }

    // ---------- Object methods ----------

    @Override
    public String getRole() {
        return "EMPLOYEE";
    }

    /** Used by search-by-name and by table sorting. */
    public boolean hasNamePart(String namePart) {
        String part = namePart == null ? "" : namePart.trim().toLowerCase();
        return part.isEmpty() || getName().toLowerCase().contains(part);
    }

    @Override
    public String toString() {
        return "EMPLOYEE #" + employeeId + " | " + getName()
                + " | " + age + " yrs | " + getDepartmentName()
                + " | " + designation
                + " | basic " + basicSalary
                + " | joined " + joiningDate;
    }
}
