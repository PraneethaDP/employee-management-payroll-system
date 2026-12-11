package ems;

import ems.model.Department;
import ems.model.Employee;
import ems.repository.EmployeeRepository;
import ems.service.EmployeeService;
import ems.util.CompanyDepartments;
import ems.util.EMSException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Phase 3 test program for the Employee Management Module (console only).
 *
 * Each numbered test prints what it does and what happened, and every check is
 * counted as PASS or FAIL. The program prints a summary at the end and exits
 * with code 1 when anything failed, so it can also be used as an automated
 * smoke test later.
 *
 * Run with:  java -cp out ems.Phase3Demo
 */
public final class Phase3Demo {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        // Phase 3 tests run against their own data file (data/test-phase3.dat),
        // so repeated runs never collide with each other or with real data.
        EmployeeRepository repository;
        EmployeeService service;
        try {
            Path testFile = Paths.get("data", "test-phase3.dat");
            Files.deleteIfExists(testFile);
            repository = new EmployeeRepository(testFile);
            service = new EmployeeService(repository);
        } catch (IOException | EMSException setupProblem) {
            System.out.println("Test setup failed: " + setupProblem.getMessage());
            System.exit(1);
            return;
        }

        Department it = CompanyDepartments.byName("IT");
        Department hr = CompanyDepartments.byName("HR");
        Department finance = CompanyDepartments.byName("Finance");

        System.out.println("=================================================================");
        System.out.println(" PHASE 3 TEST: EMPLOYEE MANAGEMENT MODULE");
        System.out.println("=================================================================");

        // ---- 1. empty state message ------------------------------------
        System.out.println("\n[1] View all employees while the list is still empty");
        List<Employee> emptyList = service.getAllEmployees();
        check("empty list has size 0", emptyList.isEmpty());
        if (emptyList.isEmpty()) {
            System.out.println("    -> No employees registered yet. Please add an employee first.");
        }

        // ---- 2. add employees -----------------------------------------
        System.out.println("\n[2] Add employees");
        Employee ravi = add(service, 1001, "Ravi Kumar", 30, "ravi.kumar@company.com",
                "+919876543210", it, "Software Engineer", 50000, LocalDate.of(2023, 4, 10));
        Employee meena = add(service, 1002, "Meena Sharma", 28, "meena.sharma@company.com",
                "+919812345678", hr, "HR Executive", 35000, LocalDate.of(2024, 1, 15));
        Employee arjun = add(service, 1003, "Arjun Verma", 35, "arjun.verma@company.com",
                "+919899887766", finance, "Financial Analyst", 42000, LocalDate.of(2022, 8, 1));

        Employee autoIdEmployee = addAuto(service, "Sneha Patil", 26, "sneha.patil@company.com",
                "+917777666555", it, "QA Engineer", 30000, LocalDate.of(2025, 2, 20));
        check("auto id employee received the next free id (1004)",
                autoIdEmployee.getEmployeeId() == 1004);
        check("count is 4 after four registrations", service.getEmployeeCount() == 4);
        printTable(service.getAllEmployees());

        // ---- 3. duplicate id -------------------------------------------
        System.out.println("\n[3] Add an employee with an existing ID (must be rejected)");
        expectFailure("duplicate id 1001", () -> service.addEmployee(1001, "Copy Cat", 40,
                "copy@company.com", "+919800000000", it, "Engineer", 20000,
                LocalDate.of(2024, 5, 5)));
        check("count is still 4", service.getEmployeeCount() == 4);

        // ---- 4. invalid input -----------------------------------------
        System.out.println("\n[4] Invalid information must be rejected with clear messages");
        expectFailure("empty name", () -> service.addEmployee(1010, "   ", 30,
                "a@company.com", "+919876543210", it, "Engineer", 20000, LocalDate.of(2024, 5, 5)));
        expectFailure("invalid email", () -> service.addEmployee(1011, "Bad Email", 30,
                "not-an-email", "+919876543210", it, "Engineer", 20000, LocalDate.of(2024, 5, 5)));
        expectFailure("invalid phone", () -> service.addEmployee(1012, "Bad Phone", 30,
                "ok@company.com", "12ab", it, "Engineer", 20000, LocalDate.of(2024, 5, 5)));
        expectFailure("age 15", () -> service.addEmployee(1013, "Too Young", 15,
                "ok@company.com", "+919876543210", it, "Engineer", 20000, LocalDate.of(2024, 5, 5)));
        expectFailure("zero salary", () -> service.addEmployee(1014, "Zero Salary", 30,
                "ok@company.com", "+919876543210", it, "Engineer", 0, LocalDate.of(2024, 5, 5)));
        expectFailure("future joining date", () -> service.addEmployee(1015, "Future Joiner", 30,
                "ok@company.com", "+919876543210", it, "Engineer", 20000, LocalDate.now().plusDays(3)));
        expectFailure("missing department", () -> service.addEmployee(1016, "No Dept", 30,
                "ok@company.com", "+919876543210", null, "Engineer", 20000, LocalDate.of(2024, 5, 5)));
        check("count is still 4 after invalid attempts", service.getEmployeeCount() == 4);

        // ---- 5. search by id ------------------------------------------
        System.out.println("\n[5] Search by employee ID");
        Optional<Employee> found = service.findEmployeeById(1002);
        check("id 1002 resolves to Meena Sharma",
                found.isPresent() && found.get().getName().equals("Meena Sharma"));
        System.out.println("    found: " + found.map(Employee::toString).orElse("(none)"));

        Employee direct = null;
        try {
            direct = service.getEmployeeById(1003);
        } catch (EMSException e) {
            System.out.println("    unexpected: " + e.getMessage());
        }
        check("getEmployeeById(1003) returns Arjun Verma",
                direct != null && direct.getName().equals("Arjun Verma"));

        System.out.println("\n[6] Search for a nonexistent employee ID");
        Optional<Employee> missing = service.findEmployeeById(9999);
        check("id 9999 resolves to empty", missing.isEmpty());
        expectFailure("getEmployeeById(9999) throws", () -> service.getEmployeeById(9999));

        // ---- 7. search by name (partial + case-insensitive) ------------
        System.out.println("\n[7] Search by name: 'RAVI' (uppercase, partial match)");
        List<Employee> byName = service.searchEmployeesByName("RAVI");
        check("name search finds exactly Ravi Kumar",
                byName.size() == 1 && byName.get(0).getName().equals("Ravi Kumar"));
        System.out.println("    results: " + byName);
        check("name search 'sh' finds Meena Sharma",
                service.searchEmployeesByName("sh").size() == 1);

        // ---- 8. search by department and designation --------------------
        System.out.println("\n[8] Search by department and designation");
        List<Employee> byDept = service.searchEmployeesByDepartment("it");
        check("department search 'it' finds Ravi and Sneha", byDept.size() == 2);
        System.out.println("    department 'it': " + names(byDept));
        List<Employee> byDesig = service.searchEmployeesByDesignation("engineer");
        check("designation search 'engineer' finds Ravi and Sneha", byDesig.size() == 2);
        System.out.println("    designation 'engineer': " + names(byDesig));

        // ---- 9. update employee ----------------------------------------
        System.out.println("\n[9] Update employee 1001 (id must stay 1001)");
        Employee updated = null;
        try {
            updated = service.updateEmployee(1001, "Ravi Kumar Updated", 31,
                    "ravi.k@company.com", "+919876543211", CompanyDepartments.byName("Finance"),
                    "Senior Software Engineer", 58000);
            System.out.println("    Employee 1001 updated successfully.");
        } catch (EMSException e) {
            System.out.println("    unexpected update failure: " + e.getMessage());
        }
        check("updated record still has id 1001", updated != null && updated.getEmployeeId() == 1001);
        check("updated salary is 58000", updated != null && updated.getBasicSalary() == 58000);
        check("updated department is Finance",
                updated != null && updated.getDepartmentName().equals("Finance"));
        Employee storedAgain = null;
        try {
            storedAgain = service.getEmployeeById(1001);
        } catch (EMSException e) {
            System.out.println("    unexpected: " + e.getMessage());
        }
        check("repository kept the updated values",
                storedAgain != null && storedAgain.getName().equals("Ravi Kumar Updated"));
        printTable(service.getAllEmployees());

        expectFailure("updating an unknown id throws", () ->
                service.updateEmployee(8888, "Ghost", 30, "g@company.com",
                        "+919876543210", it, "Engineer", 10000));

        // ---- 10. invalid update ----------------------------------------
        System.out.println("\n[10] Update with invalid values must be rejected");
        Employee beforeBadUpdate = null;
        try {
            beforeBadUpdate = service.getEmployeeById(1002);
        } catch (EMSException e) {
            System.out.println("    unexpected: " + e.getMessage());
        }
        expectFailure("update 1002 with bad email", () ->
                service.updateEmployee(1002, "Meena Sharma", 28, "nope",
                        "+919812345678", hr, "HR Executive", 35000));
        Employee afterBadUpdate = null;
        try {
            afterBadUpdate = service.getEmployeeById(1002);
        } catch (EMSException e) {
            System.out.println("    unexpected: " + e.getMessage());
        }
        check("employee 1002 unchanged after rejected update",
                beforeBadUpdate != null && afterBadUpdate != null
                        && beforeBadUpdate.getEmail().equals(afterBadUpdate.getEmail()));

        // ---- 11. delete employee ---------------------------------------
        System.out.println("\n[11] Delete employee 1003 (details shown before deletion)");
        Employee deleted = null;
        try {
            deleted = service.deleteEmployee(1003);
            System.out.println("    shown before deletion: " + deleted);
            System.out.println("    Employee 1003 deleted successfully.");
        } catch (EMSException e) {
            System.out.println("    unexpected delete failure: " + e.getMessage());
        }
        check("deleted record is Arjun Verma",
                deleted != null && deleted.getName().equals("Arjun Verma"));
        check("count is 3 after deletion", service.getEmployeeCount() == 3);
        check("deleted id 1003 no longer resolves", service.findEmployeeById(1003).isEmpty());
        expectFailure("deleting the same id again throws", () -> service.deleteEmployee(1003));
        printTable(service.getAllEmployees());

        // ---- summary ----------------------------------------------------
        System.out.println("\n=================================================================");
        System.out.println(" PHASE 3 RESULT: passed " + passed + ", failed " + failed);
        System.out.println("=================================================================");
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 3 TEST FINISHED SUCCESSFULLY.");
    }

    // ---------- helpers -------------------------------------------------

    private static Employee add(EmployeeService service, int id, String name, int age,
                               String email, String phone, Department dept,
                               String designation, double salary, LocalDate joined) {
        try {
            Employee employee = service.addEmployee(id, name, age, email, phone,
                    dept, designation, salary, joined);
            System.out.println("    Employee registered successfully: " + employee);
            return employee;
        } catch (EMSException e) {
            System.out.println("    unexpected registration failure: " + e.getMessage());
            check("registration of " + name, false);
            return null;
        }
    }

    private static Employee addAuto(EmployeeService service, String name, int age,
                                     String email, String phone, Department dept,
                                     String designation, double salary, LocalDate joined) {
        try {
            Employee employee = service.addEmployee(name, age, email, phone,
                    dept, designation, salary, joined);
            System.out.println("    Employee registered with generated id: " + employee);
            return employee;
        } catch (EMSException e) {
            System.out.println("    unexpected registration failure: " + e.getMessage());
            check("auto registration of " + name, false);
            return null;
        }
    }

    private static void printTable(List<Employee> employees) {
        if (employees.isEmpty()) {
            System.out.println("    No employees registered yet.");
            return;
        }
        System.out.println("    ---- EMPLOYEE TABLE ----");
        System.out.printf("    %-6s %-22s %-4s %-28s %-15s %-10s %-28s %-10s %-12s%n",
                "ID", "NAME", "AGE", "EMAIL", "PHONE", "DEPT", "DESIGNATION", "BASIC", "JOINED");
        for (Employee e : employees) {
            System.out.printf("    %-6d %-22s %-4d %-28s %-15s %-10s %-28s %-10.2f %-12s%n",
                    e.getEmployeeId(), e.getName(), e.getAge(), e.getEmail(), e.getPhone(),
                    e.getDepartmentName(), e.getDesignation(), e.getBasicSalary(), e.getJoiningDate());
        }
    }

    private static String names(List<Employee> employees) {
        StringBuilder sb = new StringBuilder();
        for (Employee e : employees) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(e.getName());
        }
        return "[" + sb + "]";
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("    PASS: " + description);
        } else {
            failed++;
            System.out.println("    FAIL: " + description);
        }
    }

    private static void expectFailure(String caseName, CodeThatCanFail code) {
        try {
            code.run();
            failed++;
            System.out.println("    FAIL: '" + caseName + "' was accepted but must be rejected.");
        } catch (EMSException expected) {
            passed++;
            System.out.println("    PASS: rejected '" + caseName + "' -> " + expected.getMessage());
        }
    }

    @FunctionalInterface
    private interface CodeThatCanFail {
        void run() throws EMSException;
    }
}
