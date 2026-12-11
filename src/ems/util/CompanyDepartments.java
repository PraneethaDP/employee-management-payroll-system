package ems.util;

import ems.model.Department;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The standard department catalog of the company.
 *
 * Two jobs only:
 * 1. Provide the five default departments that are written into
 *    data/departments.dat on the very first start (DepartmentRepository seeds
 *    from defaults()).
 * 2. Offer quick static lookups (findByName / findById / byName) for console
 *    demos and for tests that do not need the persisted repository.
 *
 * The persisted catalog used by the application is DepartmentRepository; this
 * class never writes files itself.
 */
public final class CompanyDepartments {

    private static final List<Department> DEFAULTS = Arrays.asList(
            new Department(1, "HR", "Hiring, policies and people care"),
            new Department(2, "IT", "Development and infrastructure"),
            new Department(3, "Finance", "Accounting, payroll and budgets"),
            new Department(4, "Sales", "Customers, offers and revenue"),
            new Department(5, "Operations", "Facilities and daily processes"));

    private CompanyDepartments() {
        // Utility class: static helpers only.
    }

    /** Fresh copy of the standard departments (callers cannot edit the master list). */
    public static List<Department> defaults() {
        return new java.util.ArrayList<>(DEFAULTS);
    }

    public static List<Department> all() {
        return defaults();
    }

    public static Optional<Department> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return DEFAULTS.stream()
                .filter(d -> d.getName().equalsIgnoreCase(name.trim()))
                .findFirst();
    }

    public static Optional<Department> findById(int id) {
        return DEFAULTS.stream()
                .filter(d -> d.getDepartmentId() == id)
                .findFirst();
    }

    public static Department byName(String name) {
        return findByName(name).orElse(null);
    }
}
