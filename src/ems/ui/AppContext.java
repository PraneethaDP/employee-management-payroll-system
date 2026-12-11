package ems.ui;

import ems.repository.AdminRepository;
import ems.repository.AttendanceRepository;
import ems.repository.DepartmentRepository;
import ems.repository.EmployeeRepository;
import ems.repository.PayrollRepository;
import ems.service.AttendanceService;
import ems.service.DepartmentService;
import ems.service.EmployeeService;
import ems.service.LoginService;
import ems.service.PayrollService;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * The application's service container (Phase 7 wiring).
 *
 * Constructing it once builds the whole object graph exactly as the phases
 * designed it: persisted repositories -> validating services -> one login
 * service. Screens receive this context and never build business objects
 * themselves, so no business logic can leak into Swing classes.
 *
 * production() loads the real data files; forTests() uses dedicated files so
 * automated smoke tests never touch user data.
 */
public final class AppContext {

    private final EmployeeService employees;
    private final AttendanceService attendance;
    private final PayrollService payroll;
    private final DepartmentService departments;
    private final LoginService login;
    private final DepartmentRepository departmentRepository;

    private AppContext(EmployeeRepository employeeRepository,
                       AttendanceRepository attendanceRepository,
                       PayrollRepository payrollRepository,
                       AdminRepository adminRepository,
                       DepartmentRepository departmentRepository) {
        EmployeeService employeeService =
                new EmployeeService(employeeRepository, attendanceRepository);
        employeeService.attachPayrollRepository(payrollRepository);
        this.employees = employeeService;
        this.attendance = new AttendanceService(attendanceRepository, employeeService);
        this.payroll = new PayrollService(payrollRepository, employeeService, this.attendance);
        this.departments = new DepartmentService(departmentRepository, employeeService);
        this.login = new LoginService(adminRepository, employeeService);
        this.departmentRepository = departmentRepository;
        this.adminCount = adminRepository.count();
    }

    /** Loads the real data files and builds the services for the desktop app. */
    public static AppContext production() throws EMSException {
        FileStorageUtil.ensureAppDataFiles();
        return new AppContext(
                new EmployeeRepository(),
                new AttendanceRepository(),
                new PayrollRepository(),
                new AdminRepository(),
                new DepartmentRepository());
    }

    /** Builds the same graph on test files (smoke tests only). */
    public static AppContext forTests(String fileTag) throws EMSException {
        Path dir = Paths.get(FileStorageUtil.DATA_DIR);
        return new AppContext(
                new EmployeeRepository(dir.resolve("test-" + fileTag + "-employees.dat")),
                new AttendanceRepository(dir.resolve("test-" + fileTag + "-attendance.dat")),
                new PayrollRepository(dir.resolve("test-" + fileTag + "-payroll.dat")),
                new AdminRepository(dir.resolve("test-" + fileTag + "-admin.dat")),
                new DepartmentRepository(dir.resolve("test-" + fileTag + "-departments.dat")));
    }

    public EmployeeService employees() {
        return employees;
    }

    public AttendanceService attendance() {
        return attendance;
    }

    public PayrollService payroll() {
        return payroll;
    }

    public DepartmentService departments() {
        return departments;
    }

    public LoginService login() {
        return login;
    }

    /** Startup summary printed by Main: proves all five stores loaded. */
    public String startupSummary() {
        return "Loaded " + employees.getEmployeeCount() + " employee(s), "
                + attendance.getTotalRecordCount() + " attendance record(s), "
                + payroll.getPayrollCount() + " payroll record(s), "
                + departments.getAllDepartments().size() + " department(s), "
                + adminCount + " admin account(s).";
    }

    private final int adminCount;

    /** Department catalog for combo boxes (read-only list of names). */
    public java.util.List<String> departmentNames() {
        return departmentRepository.all().stream()
                .map(d -> d.getName())
                .collect(java.util.stream.Collectors.toList());
    }
}
