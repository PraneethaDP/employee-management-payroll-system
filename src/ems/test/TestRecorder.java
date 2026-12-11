package ems.test;

import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal test framework (Phase 9) - standard Java only, no JUnit.
 *
 * Records one row per executed case with id, module, description, expected and
 * actual outcome plus PASS/FAIL, prints each row while running, and finally
 * writes a plain-text report file. Two assertion styles are enough for the
 * whole suite:
 *   check(...)       - boolean expectations
 *   expectFail(...)  - operations that MUST throw EMSException with a message
 */
public final class TestRecorder {

    /** Code under test that is expected to throw EMSException. */
    @FunctionalInterface
    public interface FailingCode {
        void run() throws EMSException;
    }

    private static final class Row {
        final String id;
        final String module;
        final String description;
        final String expected;
        final String actual;
        final boolean passed;

        Row(String id, String module, String description, String expected,
            String actual, boolean passed) {
            this.id = id;
            this.module = module;
            this.description = description;
            this.expected = expected;
            this.actual = actual;
            this.passed = passed;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void check(String id, String module, String description,
                      String expected, boolean condition) {
        record(id, module, description, expected,
                condition ? "matched expected outcome" : "outcome differed from expectation",
                condition);
    }

    public void expectFail(String id, String module, String description,
                           String expected, FailingCode code) {
        try {
            code.run();
            record(id, module, description, expected,
                    "operation was ACCEPTED although it had to be rejected", false);
        } catch (EMSException problem) {
            record(id, module, description, expected, problem.getMessage(), true);
        }
    }

    /** Records an unexpected framework-level failure (test code crashed). */
    public void recordError(String module, String description, Exception error) {
        record("ERR-" + (rows.size() + 1), module, description,
                "test completes without crashing",
                "exception: " + error, false);
    }

    private void record(String id, String module, String description,
                        String expected, String actual, boolean passed) {
        rows.add(new Row(id, module, description, expected, actual, passed));
        System.out.printf("  [%s] %-10s %-9s %s%n",
                passed ? "PASS" : "FAIL", id, module, description);
    }

    public int passedCount() {
        return (int) rows.stream().filter(r -> r.passed).count();
    }

    public int failedCount() {
        return (int) rows.stream().filter(r -> !r.passed).count();
    }

    /** Writes docs/TestReport.txt with every executed row and the summary. */
    public void writeReport(Path file) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(file,
                java.nio.charset.StandardCharsets.UTF_8)) {
            writer.write("EMPLOYEE MANAGEMENT AND PAYROLL SYSTEM - TEST REPORT");
            writer.newLine();
            writer.write("Generated: " + LocalDateTime.now());
            writer.newLine();
            writer.write("Total executed cases: " + rows.size()
                    + " | Passed: " + passedCount() + " | Failed: " + failedCount());
            writer.newLine();
            writer.write("Note: every PASS row below was executed in this run.");
            writer.newLine();
            writer.newLine();
            writer.write(String.format("%-10s %-11s %-58s %-40s %-46s %s%n",
                    "ID", "MODULE", "DESCRIPTION", "EXPECTED RESULT", "ACTUAL RESULT", "STATUS"));
            for (Row row : rows) {
                writer.write(String.format("%-10s %-11s %-58s %-40s %-46s %s%n",
                        row.id, row.module, truncate(row.description, 58),
                        truncate(row.expected, 40),
                        truncate(row.actual, 46),
                        row.passed ? "PASS" : "FAIL"));
            }
        }
    }

    private static String truncate(String text, int width) {
        String oneLine = text.replace("\n", " ");
        return oneLine.length() <= width ? oneLine : oneLine.substring(0, width - 3) + "...";
    }

    /** Deletes the test data files of one tag (shared by all test classes). */
    public static void cleanupTag(String tag) {
        String[] names = {"employees", "attendance", "payroll", "admin", "departments"};
        for (String name : names) {
            String base = "test-" + tag + "-" + name + ".dat";
            try {
                Files.deleteIfExists(Paths.get(FileStorageUtil.DATA_DIR, base));
                Files.deleteIfExists(Paths.get(FileStorageUtil.DATA_DIR, base + ".tmp"));
            } catch (IOException e) {
                System.out.println("cleanup note for " + base + ": " + e.getMessage());
            }
        }
    }
}
