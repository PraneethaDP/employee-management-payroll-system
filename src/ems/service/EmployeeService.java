package ems.service;

import ems.model.Department;
import ems.model.Employee;
import ems.model.Manageable;
import ems.repository.AttendanceRepository;
import ems.repository.EmployeeRepository;
import ems.repository.PayrollRepository;
import ems.util.EMSException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Business logic for employee management (service layer).
 *
 * The screens of Phase 7 will call ONLY this class, never the repository:
 * rules like "ids must be unique" or "a deleted employee also loses its
 * attendance history" live here (separation of concerns). The class implements
 * the Manageable contract as well, so employee handling can later be used
 * generically wherever a "manage records" object is enough.
 */
public class EmployeeService implements Manageable<Employee> {

    private final EmployeeRepository repository;

    /** Optional link to attendance storage (set by the application wiring). */
    private AttendanceRepository attendanceRepository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    /** Full wiring: used by the application bootstrap so deletions stay consistent. */
    public EmployeeService(EmployeeRepository repository, AttendanceRepository attendanceRepository) {
        this.repository = repository;
        this.attendanceRepository = attendanceRepository;
    }

    /** Called by the application bootstrap so deletions also clear attendance. */
    public void attachAttendanceRepository(AttendanceRepository attendanceRepository) {
        this.attendanceRepository = attendanceRepository;
    }

    /** Optional link to payroll storage (attached by the Phase 6 bootstrap). */
    private PayrollRepository payrollRepository;

    /** Called by the application bootstrap so deletions also clear payroll history. */
    public void attachPayrollRepository(PayrollRepository payrollRepository) {
        this.payrollRepository = payrollRepository;
    }

    // ---------- registration ----------

    /** Registers an employee with an explicitly chosen id. */
    public Employee addEmployee(int employeeId,
                                String name,
                                int age,
                                String email,
                                String phone,
                                Department department,
                                String designation,
                                double basicSalary,
                                LocalDate joiningDate) throws EMSException {
        if (repository.exists(employeeId)) {
            throw new EMSException("Employee ID " + employeeId
                    + " already exists. Please choose another ID.");
        }
        Employee employee = new Employee(employeeId, name, age, email, phone,
                department, designation, basicSalary, joiningDate);
        repository.save(employee);
        return employee;
    }

    /** Registers an employee and lets the system pick the next free id. */
    public Employee addEmployee(String name,
                                int age,
                                String email,
                                String phone,
                                Department department,
                                String designation,
                                double basicSalary,
                                LocalDate joiningDate) throws EMSException {
        return addEmployee(repository.nextEmployeeId(), name, age, email, phone,
                department, designation, basicSalary, joiningDate);
    }

    // ---------- reading ----------

    /** All employees, sorted by id; empty list when nobody is registered yet. */
    public List<Employee> getAllEmployees() {
        return repository.findAll();
    }

    /** Returns the employee or throws a beginner-friendly "not found" message. */
    public Employee getEmployeeById(int employeeId) throws EMSException {
        return repository.findById(employeeId)
                .orElseThrow(() -> new EMSException("No employee found with ID " + employeeId + "."));
    }

    public Optional<Employee> findEmployeeById(int employeeId) {
        return repository.findById(employeeId);
    }

    /** Used by the login service to resolve an employee login name. */
    public Employee findEmployeeByUsername(String username) {
        return repository.findByUsername(username);
    }

    public int getEmployeeCount() {
        return repository.count();
    }

    // ---------- updating (employee id never changes) ----------

    public Employee updateEmployee(int employeeId,
                                   String name,
                                   int age,
                                   String email,
                                   String phone,
                                   Department department,
                                   String designation,
                                   double basicSalary) throws EMSException {
        Employee employee = getEmployeeById(employeeId); // must exist
        // Every setter validates again, so bad values stop here.
        employee.setName(name);
        employee.setAge(age);
        employee.setEmail(email);
        employee.setPhone(phone);
        employee.setDepartment(department);
        employee.setDesignation(designation);
        employee.setBasicSalary(basicSalary);
        repository.update(employee);
        return employee;
    }

    // ---------- deleting ----------

    /**
     * Removes the employee and returns the deleted record for the confirmation
     * screen. Attendance history and payroll history of the employee are removed
     * as well, so no orphan records are left behind in attendance.dat/payroll.dat.
     */
    public Employee deleteEmployee(int employeeId) throws EMSException {
        Employee deleted = repository.deleteById(employeeId);
        if (attendanceRepository != null) {
            attendanceRepository.deleteByEmployee(employeeId);
        }
        if (payrollRepository != null) {
            payrollRepository.deleteByEmployee(employeeId);
        }
        return deleted;
    }

    // ---------- searching (partial + case-insensitive) ----------

    public List<Employee> searchEmployeesByName(String namePart) {
        return repository.findByName(namePart);
    }

    public List<Employee> searchEmployeesByDepartment(String departmentPart) {
        return repository.findByDepartment(departmentPart);
    }

    public List<Employee> searchEmployeesByDesignation(String designationPart) {
        return repository.findByDesignation(designationPart);
    }

    // ---------- statistics (used by the dashboard in a later phase) ----------

    /** Department name -> employee count, alphabetically sorted. */
    public Map<String, Long> countByDepartment() {
        return repository.findAll().stream()
                .collect(Collectors.groupingBy(Employee::getDepartmentName,
                        TreeMap::new,
                        Collectors.counting()));
    }

    // ---------- Manageable<String id> bridge ----------

    @Override
    public void add(Employee record) throws EMSException {
        if (record == null) {
            throw new EMSException("Employee record must not be empty.");
        }
        repository.save(record);
    }

    @Override
    public void update(Employee record) throws EMSException {
        repository.update(record);
    }

    @Override
    public void delete(String id) throws EMSException {
        repository.delete(id);
    }

    @Override
    public Optional<Employee> findById(String id) {
        return repository.findById(id);
    }

    @Override
    public List<Employee> findByName(String namePart) {
        return repository.findByName(namePart);
    }

    @Override
    public List<Employee> findAll() {
        return repository.findAll();
    }
}
