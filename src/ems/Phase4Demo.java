package ems;

import ems.model.Admin;
import ems.model.Department;
import ems.model.Employee;
import ems.repository.AdminRepository;
import ems.repository.DepartmentRepository;
import ems.repository.EmployeeRepository;
import ems.service.EmployeeService;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Phase 4 test program: permanent data storage (console only).
 *
 * "Closing the application" is simulated exactly the way it happens in real
 * life: all repository/service objects are dropped, so nothing is kept in
 * memory. "Restarting" means constructing fresh repositories that can only get
 * their data back by reading the serialized file from disk. Every test prints
 * PASS or FAIL and the program exits with code 1 when something failed.
 *
 * All employee tests use data/test-phase4*.dat, never the real employees.dat.
 * Run with:  java -cp out ems.Phase4Demo
 */
public final class Phase4Demo {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println(" PHASE 4 TEST: PERMANENT DATA STORAGE (SERIALIZATION)");
        System.out.println("=================================================================");

        try {
            testAppDataFilesExist();
            testEmployeePersistenceAcrossRestarts();
            testMissingFileStartsEmpty();
            testCorruptedFileIsBackedUpNotDeleted();
            testAdminAndDepartmentFiles();
        } catch (IOException | EMSException e) {
            System.out.println("UNEXPECTED PROBLEM: " + e.getMessage());
            failed++;
        }

        cleanupTestFiles();

        System.out.println("\n=================================================================");
        System.out.println(" PHASE 4 RESULT: passed " + passed + ", failed " + failed);
        System.out.println("=================================================================");
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 4 TEST FINISHED SUCCESSFULLY.");
    }

    // ------------------------------------------------------------------
    // Test A: the five application data files exist after bootstrap.
    // ------------------------------------------------------------------
    private static void testAppDataFilesExist() throws IOException, EMSException {
        System.out.println("\n[A] Application data files are created in the data folder");
        FileStorageUtil.ensureAppDataFiles();
        String[] names = {
                FileStorageUtil.EMPLOYEES_FILE, FileStorageUtil.ATTENDANCE_FILE,
                FileStorageUtil.PAYROLL_FILE, FileStorageUtil.ADMIN_FILE,
                FileStorageUtil.DEPARTMENTS_FILE};
        for (String name : names) {
            Path file = Paths.get(FileStorageUtil.DATA_DIR, name);
            check("file exists: " + name, Files.exists(file));
            System.out.println("    created/available: " + file.toAbsolutePath());
        }
    }

    // ------------------------------------------------------------------
    // Tests 1-8 from the phase plan: add -> close -> restart -> verify,
    // then update -> restart -> verify, then delete -> restart -> verify.
    // ------------------------------------------------------------------
    private static void testEmployeePersistenceAcrossRestarts() throws IOException, EMSException {
        Path testFile = Paths.get(FileStorageUtil.DATA_DIR, "test-phase4.dat");
        Files.deleteIfExists(testFile);
        deleteCorruptBackups("test-phase4.dat");

        System.out.println("\n[1] Add three employees (saved to " + testFile + ")");
        Department it = new DepartmentRepository().byName("IT");
        Department hr = new DepartmentRepository().byName("HR");
        EmployeeRepository repoA = new EmployeeRepository(testFile);
        EmployeeService serviceA = new EmployeeService(repoA);
        serviceA.addEmployee(2001, "Ravi Kumar", 30, "ravi.k@company.com", "+919876543210",
                it, "Software Engineer", 50000, LocalDate.of(2023, 4, 10));
        serviceA.addEmployee(2002, "Meena Sharma", 28, "meena.s@company.com", "+919812345678",
                hr, "HR Executive", 35000, LocalDate.of(2024, 1, 15));
        serviceA.addEmployee(2003, "Arjun Verma", 35, "arjun.v@company.com", "+919899887766",
                it, "Team Lead", 42000, LocalDate.of(2022, 8, 1));
        check("three employees are in memory", serviceA.getEmployeeCount() == 3);

        System.out.println("[2] Application closed completely (all objects dropped).");
        repoA = null;
        serviceA = null;
        System.out.println("    (memory references removed; only the file survives)");

        System.out.println("[3] Restart the application and load " + testFile);
        EmployeeRepository repoB = new EmployeeRepository(testFile);
        EmployeeService serviceB = new EmployeeService(repoB);

        System.out.println("[4] Verify that all three employees are still available.");
        check("three employees were reloaded from file", serviceB.getEmployeeCount() == 3);
        Optional<Employee> ravi = serviceB.findEmployeeById(2001);
        check("employee 2001 survived with all details",
                ravi.isPresent()
                        && ravi.get().getName().equals("Ravi Kumar")
                        && ravi.get().getEmail().equals("ravi.k@company.com")
                        && ravi.get().getBasicSalary() == 50000
                        && ravi.get().getDesignation().equals("Software Engineer"));
        check("employees 2002 and 2003 also survived",
                serviceB.findEmployeeById(2002).isPresent() && serviceB.findEmployeeById(2003).isPresent());

        System.out.println("[5] Update employee 2002, close and restart again.");
        serviceB.updateEmployee(2002, "Meena Sharma", 29, "meena.sharma@company.com",
                "+919812345679", hr, "Senior HR Executive", 41000);
        repoB = null;
        serviceB = null;

        EmployeeRepository repoC = new EmployeeRepository(testFile);
        EmployeeService serviceC = new EmployeeService(repoC);

        System.out.println("[6] Verify the updated information was retained.");
        Employee meena = null;
        try {
            meena = serviceC.getEmployeeById(2002);
        } catch (EMSException e) {
            System.out.println("    unexpected: " + e.getMessage());
        }
        check("updated values were retained",
                meena != null
                        && meena.getBasicSalary() == 41000
                        && meena.getDesignation().equals("Senior HR Executive")
                        && meena.getEmail().equals("meena.sharma@company.com"));
        Employee arjunBefore = null;
        try {
            arjunBefore = serviceC.getEmployeeById(2003);
        } catch (EMSException e) {
            System.out.println("    unexpected: " + e.getMessage());
        }
        check("updating one employee did not change the others",
                arjunBefore != null && arjunBefore.getBasicSalary() == 42000
                        && arjunBefore.getName().equals("Arjun Verma"));

        System.out.println("[7] Delete employee 2001, close and restart again.");
        serviceC.deleteEmployee(2001);
        repoC = null;
        serviceC = null;

        EmployeeRepository repoD = new EmployeeRepository(testFile);
        EmployeeService serviceD = new EmployeeService(repoD);

        System.out.println("[8] Verify the deleted employee does not reappear.");
        check("two employees remain after reload", serviceD.getEmployeeCount() == 2);
        check("deleted employee 2001 is gone", serviceD.findEmployeeById(2001).isEmpty());
        check("other employees kept their id (no accidental renumbering)",
                serviceD.findEmployeeById(2002).isPresent() && serviceD.findEmployeeById(2003).isPresent());

        // Duplicate protection still works against re-adding a persisted id.
        EmployeeRepository repoE = new EmployeeRepository(testFile);
        EmployeeService serviceE = new EmployeeService(repoE);
        expectFailure("duplicate id 2002 is rejected even after reload", () ->
                serviceE.addEmployee(2002, "Second Meena", 28, "x@company.com",
                        "+919876543210", hr, "HR Executive", 30000, LocalDate.of(2024, 2, 1)));
        check("file count still matches memory (2)",
                serviceE.getEmployeeCount() == repoE.count());
    }

    // ------------------------------------------------------------------
    // Test 9: missing data file behaves like a clean first start.
    // ------------------------------------------------------------------
    private static void testMissingFileStartsEmpty() throws IOException, EMSException {
        Path missingFile = Paths.get(FileStorageUtil.DATA_DIR, "test-phase4-missing.dat");
        Files.deleteIfExists(missingFile);
        deleteCorruptBackups("test-phase4-missing.dat");

        System.out.println("\n[9] Start with no data file present (" + missingFile + ")");
        EmployeeRepository repo = new EmployeeRepository(missingFile);
        EmployeeService service = new EmployeeService(repo);
        check("missing file starts with an empty employee list", service.getAllEmployees().isEmpty());
        System.out.println("    -> No employees registered yet. Please add an employee first.");
    }

    // ------------------------------------------------------------------
    // Test 10: corrupted serialized file -> backup kept, data not destroyed.
    // ------------------------------------------------------------------
    private static void testCorruptedFileIsBackedUpNotDeleted() throws IOException, EMSException {
        Path corruptFile = Paths.get(FileStorageUtil.DATA_DIR, "test-phase4-corrupt.dat");
        Files.deleteIfExists(corruptFile);
        deleteCorruptBackups("test-phase4-corrupt.dat");

        System.out.println("\n[10] Corrupt a saved data file and restart");
        Department it = new DepartmentRepository().byName("IT");
        EmployeeRepository goodRepo = new EmployeeRepository(corruptFile);
        EmployeeService goodService = new EmployeeService(goodRepo);
        goodService.addEmployee(3001, "Original Record", 40, "orig@company.com",
                "+919876543210", it, "Engineer", 45000, LocalDate.of(2020, 6, 1));
        goodRepo = null;
        goodService = null;

        // Destroy the file content on purpose (like a power cut during writing).
        Files.write(corruptFile, "this is definitely not a serialized java object"
                .getBytes(StandardCharsets.UTF_8));
        System.out.println("    file content was replaced with garbage bytes.");

        EmployeeRepository repo = new EmployeeRepository(corruptFile);
        EmployeeService service = new EmployeeService(repo);
        check("corrupted file loads as an empty list (application continues)",
                service.getAllEmployees().isEmpty());

        boolean backupExists = false;
        try (Stream<Path> entries = Files.list(corruptFile.getParent())) {
            backupExists = entries.anyMatch(p -> {
                String name = p.getFileName().toString();
                return name.startsWith("test-phase4-corrupt.dat.")
                        && name.endsWith(".corrupt");
            });
        }
        check("the damaged file was preserved as a .corrupt backup (nothing deleted)",
                backupExists);
        System.out.println("    backups in data folder matching pattern: "
                + listCorruptBackups("test-phase4-corrupt.dat"));

        // After the incident the application keeps working and saving again.
        Employee saved = service.addEmployee(3002, "Recovered Record", 33, "recovered@company.com",
                "+919876543211", it, "Engineer", 40000, LocalDate.of(2021, 3, 5));
        check("saving works again after the corrupted file incident", saved.getEmployeeId() == 3002);
        EmployeeRepository repo2 = new EmployeeRepository(corruptFile);
        check("the new record persists across a restart", repo2.findById(3002).isPresent());
    }

    // ------------------------------------------------------------------
    // Real application files: seeded admin and department catalogs.
    // ------------------------------------------------------------------
    private static void testAdminAndDepartmentFiles() throws IOException, EMSException {
        System.out.println("\n[B] admin.dat and departments.dat (real application files)");
        AdminRepository admins = new AdminRepository();
        Admin admin = admins.authenticate("admin", "admin123");
        check("default admin login admin/admin123 works", admin != null);
        System.out.println("    admin authenticated: " + admin);
        check("wrong admin password is rejected",
                admins.authenticate("admin", "wrong") == null);

        DepartmentRepository departments = new DepartmentRepository();
        List<Department> all = departments.all();
        check("five departments are stored permanently", all.size() == 5);
        System.out.println("    stored departments: " + all);
        check("department lookup by name works",
                departments.findByName("finance").isPresent());
    }

    // ---------- helpers ------------------------------------------------

    private static String listCorruptBackups(String baseName) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String name : corruptBackupNames(baseName)) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(name);
        }
        return sb.length() == 0 ? "(none)" : "[" + sb + "]";
    }

    private static List<String> corruptBackupNames(String baseName) throws IOException {
        Path dir = Paths.get(FileStorageUtil.DATA_DIR);
        List<String> names = new java.util.ArrayList<>();
        if (!Files.exists(dir)) {
            return names;
        }
        try (Stream<Path> entries = Files.list(dir)) {
            entries.forEach(p -> {
                String name = p.getFileName().toString();
                if (name.startsWith(baseName + ".") && name.endsWith(".corrupt")) {
                    names.add(name);
                }
            });
        }
        return names;
    }

    private static void deleteCorruptBackups(String baseName) throws IOException {
        for (String name : corruptBackupNames(baseName)) {
            Files.deleteIfExists(Paths.get(FileStorageUtil.DATA_DIR, name));
        }
    }

    /** Removes test-only files; real application data files are never touched. */
    private static void cleanupTestFiles() {
        String[] testFiles = {"test-phase4.dat", "test-phase4.dat.tmp",
                "test-phase4-missing.dat", "test-phase4-corrupt.dat",
                "test-phase4-corrupt.dat.tmp"};
        for (String name : testFiles) {
            try {
                Files.deleteIfExists(Paths.get(FileStorageUtil.DATA_DIR, name));
                deleteCorruptBackups(name.replace(".dat.tmp", ".dat"));
                deleteCorruptBackups(name.replace(".tmp", ""));
            } catch (IOException e) {
                System.out.println("cleanup note for " + name + ": " + e.getMessage());
            }
        }
        System.out.println("\nTest-only data files removed; employees.dat, attendance.dat, "
                + "payroll.dat, admin.dat and departments.dat remain untouched.");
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
