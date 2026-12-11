package ems.test;

import ems.model.Employee;
import ems.ui.AppContext;
import ems.util.EMSException;

import java.time.LocalDate;
import java.util.List;

/**
 * Employee management tests (Phase 9) covering the full CRUD and validation
 * list, including duplicate IDs and nonexistent-record searches.
 */
public final class EmployeeTests {

    private EmployeeTests() {
    }

    public static void run(TestRecorder r) throws EMSException {
        System.out.println("\n== MODULE: EMPLOYEE MANAGEMENT ==");
        AppContext app = AppContext.forTests("t9emp");
        ems.model.Department it = app.departments().byName("IT");
        LocalDate joined = LocalDate.of(2024, 3, 1);

        Employee added = app.employees().addEmployee("Meena Sharma", 28,
                "meena.s@company.com", "+919812345678", it,
                "QA Engineer", 35000, joined);
        r.check("TC-EMP-01", "Employee", "Add a new employee with valid details",
                "Employee stored with generated id",
                added != null && app.employees().getEmployeeCount() == 1);

        int duplicateId = added.getEmployeeId();
        r.expectFail("TC-EMP-02", "Employee", "Add duplicate employee ID",
                "EMSException: Employee ID ... already exists",
                () -> app.employees().addEmployee(duplicateId, "Copy", 30,
                        "copy@company.com", "+919800000000", it, "Engineer",
                        30000, joined));

        r.expectFail("TC-EMP-03", "Employee", "Add employee with missing name",
                "EMSException about the empty name",
                () -> app.employees().addEmployee("   ", 30, "a@company.com",
                        "+919876543210", it, "Engineer", 30000, joined));

        r.expectFail("TC-EMP-04", "Employee", "Add employee with invalid email",
                "EMSException about the email format",
                () -> app.employees().addEmployee("Anita", 30, "nope",
                        "+919876543210", it, "Engineer", 30000, joined));

        r.expectFail("TC-EMP-05", "Employee", "Add employee with invalid phone",
                "EMSException about the phone format",
                () -> app.employees().addEmployee("Anita", 30, "a@company.com",
                        "12ab", it, "Engineer", 30000, joined));

        r.expectFail("TC-EMP-06", "Employee", "Add employee with negative salary",
                "EMSException: Basic salary must be a positive number",
                () -> app.employees().addEmployee("Anita", 30, "a@company.com",
                        "+919876543210", it, "Engineer", -5000, joined));

        r.check("TC-EMP-07", "Employee", "View employee list",
                "List shows the stored employee",
                app.employees().getAllEmployees().size() == 1
                        && app.employees().getAllEmployees().get(0).getName()
                                .equals("Meena Sharma"));

        int id = added.getEmployeeId();
        r.check("TC-EMP-08", "Employee", "Search by employee ID",
                "Lookup resolves the stored employee",
                app.employees().findEmployeeById(id).isPresent());

        r.check("TC-EMP-09", "Employee",
                "Search by partial, uppercase employee name",
                "Name search finds the employee",
                app.employees().searchEmployeesByName("MEENA").size() == 1);

        app.employees().updateEmployee(id, "Meena Sharma", 29,
                "meena.sharma@company.com", "+919812345679", it,
                "Senior QA Engineer", 41000);
        Employee updated = app.employees().getEmployeeById(id);
        r.check("TC-EMP-10", "Employee", "Update employee information",
                "New designation/salary stored, id unchanged",
                updated.getDesignation().equals("Senior QA Engineer")
                        && updated.getBasicSalary() == 41000
                        && updated.getEmployeeId() == id);

        Employee deleted = app.employees().deleteEmployee(id);
        r.check("TC-EMP-11", "Employee", "Delete employee",
                "Record removed from the store",
                deleted.getEmployeeId() == id && app.employees().getEmployeeCount() == 0);

        r.check("TC-EMP-12", "Employee", "Search for nonexistent employee by ID",
                "Lookup resolves to empty",
                app.employees().findEmployeeById(98765).isEmpty());

        r.expectFail("TC-EMP-13", "Employee",
                "Delete a nonexistent employee",
                "EMSException: No employee found ...",
                () -> app.employees().deleteEmployee(98765));

        r.check("TC-EMP-14", "Employee", "Name search with no match returns empty list",
                "Empty result list",
                app.employees().searchEmployeesByName("zzz").isEmpty());

        List<Employee> all = app.employees().getAllEmployees();
        r.check("TC-EMP-15", "Employee", "List stays consistent after all operations",
                "Empty list after the single deletion",
                all.isEmpty());

        TestRecorder.cleanupTag("t9emp");
    }
}
