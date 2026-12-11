package ems.service;

import ems.model.Attendance;
import ems.model.AttendanceSummary;
import ems.model.Employee;
import ems.repository.AttendanceRepository;
import ems.util.EMSException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for attendance management (service layer, Phase 5).
 *
 * Rules enforced here (never in the UI):
 * - Attendance can only be marked for an employee that exists.
 * - The date must not be in the future.
 * - The date must not be before the employee's joining date.
 * - Marking an already marked day corrects that day instead of duplicating it.
 *
 * Statistics are returned as small AttendanceSummary objects, which the payroll
 * phase (absence deductions) and the dashboard phase can consume directly.
 */
public class AttendanceService {

    private final AttendanceRepository repository;
    private final EmployeeService employees;

    public AttendanceService(AttendanceRepository repository, EmployeeService employees) {
        this.repository = repository;
        this.employees = employees;
    }

    // ---------- marking ----------

    /** Marks one day for one employee as PRESENT or ABSENT (with correction). */
    public Attendance markAttendance(int employeeId, LocalDate date, Attendance.Status status)
            throws EMSException {
        Employee employee = employees.getEmployeeById(employeeId); // unknown id -> clear error
        if (date == null) {
            throw new EMSException("Attendance date must be selected before marking.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new EMSException("Attendance cannot be marked for a future date ("
                    + date + ").");
        }
        if (date.isBefore(employee.getJoiningDate())) {
            throw new EMSException("Attendance date " + date + " is before the joining date of "
                    + "employee " + employeeId + " (" + employee.getJoiningDate() + ").");
        }
        return repository.mark(employeeId, date, status);
    }

    public Attendance markPresent(int employeeId, LocalDate date) throws EMSException {
        return markAttendance(employeeId, date, Attendance.Status.PRESENT);
    }

    public Attendance markAbsent(int employeeId, LocalDate date) throws EMSException {
        return markAttendance(employeeId, date, Attendance.Status.ABSENT);
    }

    // ---------- views ----------

    /** Monthly attendance of one employee, ordered by day. */
    public List<Attendance> getMonthlyAttendance(int employeeId, YearMonth month)
            throws EMSException {
        employees.getEmployeeById(employeeId); // validates the employee id
        return repository.findByEmployeeAndMonth(employeeId, month);
    }

    /** Every marked day of one employee across all months. */
    public List<Attendance> getAllAttendanceOfEmployee(int employeeId) throws EMSException {
        employees.getEmployeeById(employeeId);
        return repository.findByEmployee(employeeId);
    }

    /** Admin view: every record of one month across all employees. */
    public List<Attendance> getRecordsForMonth(YearMonth month) {
        return repository.findByMonth(month);
    }

    public List<Attendance> getAllRecords() {
        return repository.allSortedById();
    }

    /** Employees marked PRESENT on the given day (dashboard card). */
    public int getPresentCountForDate(LocalDate date) {
        return (int) repository.findByDate(date).stream().filter(Attendance::isPresent).count();
    }

    /** Employees marked ABSENT on the given day (dashboard card). */
    public int getAbsentCountForDate(LocalDate date) {
        return (int) repository.findByDate(date).stream().filter(a -> !a.isPresent()).count();
    }

    public int getTotalRecordCount() {
        return repository.count();
    }

    // ---------- statistics ----------

    /** Counted monthly summary for one employee (present/absent/recorded days). */
    public AttendanceSummary getAttendanceSummary(int employeeId, YearMonth month)
            throws EMSException {
        Employee employee = employees.getEmployeeById(employeeId);
        List<Attendance> monthRecords = repository.findByEmployeeAndMonth(employeeId, month);
        int present = (int) monthRecords.stream().filter(Attendance::isPresent).count();
        int absent = monthRecords.size() - present;
        return new AttendanceSummary(employeeId, month,
                month == null ? 0 : month.lengthOfMonth(),
                monthRecords.size(), present, absent);
    }

    /**
     * Summaries for every employee of the month, ordered by employee id.
     * Employees without any marked day appear with zero recorded days, so the
     * dashboard never silently drops people.
     */
    public List<AttendanceSummary> getMonthlySummaries(YearMonth month) {
        return employees.getAllEmployees().stream()
                .map(e -> {
                    try {
                        return getAttendanceSummary(e.getEmployeeId(), month);
                    } catch (EMSException unexpected) {
                        // The employee was just validated by getAllEmployees, so
                        // this branch cannot happen; kept for safe compilation.
                        return new AttendanceSummary(e.getEmployeeId(), month,
                                month == null ? 0 : month.lengthOfMonth(), 0, 0, 0);
                    }
                })
                .sorted((a, b) -> Integer.compare(a.getEmployeeId(), b.getEmployeeId()))
                .collect(Collectors.toList());
    }
}
