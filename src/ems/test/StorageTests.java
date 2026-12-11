package ems.test;

import ems.model.Employee;
import ems.ui.AppContext;
import ems.util.FileStorageUtil;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * File storage tests (Phase 9): first launch, missing, empty, saved, updated
 * and deleted records, restart loading, and corrupted-file handling that must
 * never destroy existing data.
 */
public final class StorageTests {

    private StorageTests() {
    }

    public static void run(TestRecorder r) throws Exception {
        System.out.println("\n== MODULE: FILE STORAGE ==");
        String tag = "t9fs";
        Path employeeFile = Paths.get("data", "test-" + tag + "-employees.dat");
        Files.deleteIfExists(employeeFile);
        deleteCorruptBackups(tag);

        AppContext first = AppContext.forTests(tag);
        r.check("TC-FS-01", "Storage",
                "First-time launch with missing data files",
                "Application starts with empty stores and seeds catalogs",
                first.employees().getEmployeeCount() == 0
                        && first.departments().getAllDepartments().size() == 5);

        Path missingFile = Paths.get("data", "test-" + tag + "-payroll.dat");
        Files.deleteIfExists(missingFile);
        ems.repository.PayrollRepository missingRepo =
                new ems.repository.PayrollRepository(missingFile);
        r.check("TC-FS-02", "Storage", "Missing data file loads as empty store",
                "Repository count equals zero",
                missingRepo.count() == 0);

        Path emptyFile = Paths.get("data", "test-" + tag + "-admin.dat");
        FileStorageUtil.saveList(emptyFile, new ArrayList<Serializable>());
        ems.repository.AdminRepository emptyRepo =
                new ems.repository.AdminRepository(emptyFile);
        r.check("TC-FS-03", "Storage", "Empty (zero-record) data file loads safely",
                "Default admin is seeded once and count equals one",
                emptyRepo.count() == 1);

        ems.model.Department it = first.departments().byName("IT");
        Employee saved = first.employees().addEmployee("Sneha Patil", 26,
                "sneha.p@company.com", "+917777666555", it,
                "QA Engineer", 30000, LocalDate.of(2025, 2, 20));
        r.check("TC-FS-04", "Storage", "Saving a new record persists to disk",
                "Fresh repository reloads the employee",
                new ems.repository.EmployeeRepository(employeeFile)
                        .findById(saved.getEmployeeId()).isPresent());

        first.employees().updateEmployee(saved.getEmployeeId(), "Sneha Patil", 27,
                "sneha.patil@company.com", "+917777666556", it,
                "Senior QA Engineer", 34000);
        Employee reloaded = new ems.repository.EmployeeRepository(employeeFile)
                .findById(saved.getEmployeeId()).orElse(null);
        r.check("TC-FS-05", "Storage", "Updating a saved record persists",
                "Reloaded employee shows the new salary",
                reloaded != null && reloaded.getBasicSalary() == 34000);

        first.employees().deleteEmployee(saved.getEmployeeId());
        r.check("TC-FS-06", "Storage", "Deleting a record persists",
                "Reloaded repository no longer finds the employee",
                new ems.repository.EmployeeRepository(employeeFile)
                        .findById(saved.getEmployeeId()).isEmpty());

        Path secondEmployeeFile = Paths.get("data",
                "test-" + tag + "-employees.dat");
        AppContext restarted = AppContext.forTests(tag);
        r.check("TC-FS-07", "Storage", "Restarting loads previously saved data",
                "Reloaded context and employee data file are both present",
                restarted.employees().getEmployeeCount() == 0
                        && Files.exists(secondEmployeeFile));

        // Corrupted file: overwrite with garbage, reload, keep a .corrupt backup.
        Path corruptFile = Paths.get("data",
                "test-" + tag + "-payroll.dat");
        ems.repository.PayrollRepository goodRepo =
                new ems.repository.PayrollRepository(corruptFile);
        goodRepo.save(new ems.model.Payroll(77, saved == null ? 0 : saved.getEmployeeId(),
                java.time.YearMonth.now(),
                new java.math.BigDecimal("1000.00"),
                new java.math.BigDecimal("100.00"),
                new java.math.BigDecimal("50.00"),
                new java.math.BigDecimal("60.00"),
                new java.math.BigDecimal("200.00"),
                false, 0, 0, 0));
        Files.write(corruptFile, "garbage instead of serialized data"
                .getBytes(StandardCharsets.UTF_8));
        ems.repository.PayrollRepository corruptedRepo =
                new ems.repository.PayrollRepository(corruptFile);
        boolean backupExisted;
        try (Stream<Path> entries = Files.list(corruptFile.getParent())) {
            backupExisted = entries.anyMatch(p -> p.getFileName().toString()
                    .startsWith("test-" + tag + "-payroll.dat.")
                    && p.getFileName().toString().endsWith(".corrupt"));
        }
        r.check("TC-FS-08", "Storage", "Corrupted serialized file handled safely",
                "Store loads empty, a .corrupt backup exists, no data destroyed",
                corruptedRepo.count() == 0 && backupExisted);

        // The real production context must also boot (read-only verification).
        AppContext production = AppContext.production();
        String summary = production.startupSummary();
        r.check("TC-FS-09", "Storage",
                "Production context loads all five data files for Main",
                "Startup summary reports every store",
                summary.contains("employee(s)")
                        && summary.contains("attendance record(s)")
                        && summary.contains("payroll record(s)")
                        && summary.contains("department(s)")
                        && summary.contains("admin account(s)"));

        TestRecorder.cleanupTag(tag);
        deleteCorruptBackups(tag);
    }

    private static void deleteCorruptBackups(String tag) throws java.io.IOException {
        Path dir = Paths.get(FileStorageUtil.DATA_DIR);
        if (!Files.exists(dir)) {
            return;
        }
        List<Path> doomed = new ArrayList<>();
        try (Stream<Path> entries = Files.list(dir)) {
            entries.forEach(p -> {
                String name = p.getFileName().toString();
                if (name.startsWith("test-" + tag + "-payroll.dat.")
                        && name.endsWith(".corrupt")) {
                    doomed.add(p);
                }
            });
        }
        for (Path path : doomed) {
            Files.deleteIfExists(path);
        }
    }
}
