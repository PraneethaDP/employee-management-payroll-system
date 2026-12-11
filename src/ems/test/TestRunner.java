package ems.test;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Phase 9 test runner: executes every module suite with the pure-Java
 * assertion recorder and writes docs/TestReport.txt. Exits with code 1 when
 * any executed case fails.
 *
 * Run with:  java -cp out ems.test.TestRunner
 */
public final class TestRunner {

    public static void main(String[] args) {
        System.out.println("=================================================================");
        System.out.println(" PHASE 9: AUTOMATED TEST SUITE (standard Java only)");
        System.out.println("=================================================================");
        TestRecorder recorder = new TestRecorder();
        recorderRef = recorder;

        runSuite("LOGIN", () -> LoginTests.run(recorder));
        runSuite("EMPLOYEE", () -> EmployeeTests.run(recorder));
        runSuite("ATTENDANCE", () -> AttendanceTests.run(recorder));
        runSuite("PAYROLL", () -> PayrollTests.run(recorder));
        runSuite("STORAGE", () -> StorageTests.run(recorder));

        Path report = Paths.get("docs", "TestReport.txt");
        try {
            recorder.writeReport(report);
            System.out.println("\nReport written to " + report.toAbsolutePath());
        } catch (java.io.IOException e) {
            System.out.println("Could not write the report file: " + e.getMessage());
        }

        System.out.println("\n=================================================================");
        System.out.println(" PHASE 9 RESULT: executed " + (recorder.passedCount() + recorder.failedCount())
                + " cases | passed " + recorder.passedCount()
                + " | failed " + recorder.failedCount());
        System.out.println("=================================================================");
        if (recorder.failedCount() > 0) {
            System.exit(1);
        }
        System.out.println(" PHASE 9 TEST SUITE FINISHED SUCCESSFULLY.");
    }

    private interface Suite {
        void run() throws Exception;
    }

    private static void runSuite(String name, Suite suite) {
        TestRecorder recorderForErrors = recorderRef;
        try {
            suite.run();
        } catch (Exception crash) {
            recorderForErrors.recordError(name, "Suite completed without crashing", crash);
        }
    }

    private static TestRecorder recorderRef;
}
