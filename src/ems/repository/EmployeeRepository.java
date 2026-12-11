package ems.repository;

import ems.model.Employee;
import ems.model.Manageable;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Permanent storage for employees (repository layer, Phase 4).
 *
 * Startup : the constructor loads data/employees.dat. A missing file simply
 *           means "first start" and gives an empty store. A damaged file is
 *           backed up as "*.corrupt" (never deleted) and the store starts
 *           empty with a printed warning.
 * Runtime : employees live in a LinkedHashMap (fast find-by-id, duplicate ids
 *           impossible to sneak past save()).
 * Saving  : every add/update/delete immediately rewrites the file through
 *           FileStorageUtil.saveList, which writes atomically, so memory and
 *           disk can never drift apart - not even if the power fails.
 *
 * The Path constructor exists for automated tests, which use their own data
 * file and never touch the user's real employees.dat.
 */
public final class EmployeeRepository implements Manageable<Employee> {

    private final Path dataFile;
    private final Map<Integer, Employee> employees = new LinkedHashMap<>();

    /** Production constructor: permanent storage in data/employees.dat. */
    public EmployeeRepository() throws EMSException {
        this(FileStorageUtil.dataFile(FileStorageUtil.EMPLOYEES_FILE));
    }

    /** Test constructor: storage in any file, e.g. data/test-phase4.dat. */
    public EmployeeRepository(Path dataFile) throws EMSException {
        this.dataFile = dataFile;
        loadFromDisk();
    }

    // ---------- persistence ----------

    private void loadFromDisk() {
        try {
            for (Employee saved : FileStorageUtil.loadList(dataFile, Employee.class)) {
                // putIfAbsent keeps ids unique even if a hand-edited file ever
                // contains the same id twice (first record wins, nothing crashes).
                employees.putIfAbsent(saved.getEmployeeId(), saved);
            }
        } catch (EMSException e) {
            // Damaged or invalid file: continue with an empty store, loudly.
            // FileStorageUtil already preserved the old file as a .corrupt copy.
            System.out.println("WARNING while loading employees: " + e.getMessage());
        }
    }

    /** Rewrites the data file with the current in-memory records (atomic). */
    private void saveToDisk() throws EMSException {
        FileStorageUtil.saveList(dataFile, findAll());
    }

    // ---------- int-based operations ----------

    public boolean exists(int employeeId) {
        return employees.containsKey(employeeId);
    }

    /** Inserts a NEW employee and saves. Duplicate ids are rejected. */
    public void save(Employee employee) throws EMSException {
        if (employee == null) {
            throw new EMSException("Employee record must not be empty.");
        }
        if (exists(employee.getEmployeeId())) {
            throw new EMSException("Employee ID " + employee.getEmployeeId()
                    + " already exists. Employee IDs must be unique.");
        }
        employees.put(employee.getEmployeeId(), employee);
        saveToDisk();
    }

    public Optional<Employee> findById(int employeeId) {
        return Optional.ofNullable(employees.get(employeeId));
    }

    /** Employee whose login username matches exactly (employee login support). */
    public Employee findByUsername(String username) {
        if (username == null) {
            return null;
        }
        for (Employee employee : employees.values()) {
            if (employee.getUsername().equals(username)) {
                return employee;
            }
        }
        return null;
    }

    /** Replaces the stored record of an EXISTING employee id and saves. */
    public void update(Employee employee) throws EMSException {
        if (employee == null || !exists(employee.getEmployeeId())) {
            throw new EMSException("Cannot update: employee ID "
                    + (employee == null ? "?" : employee.getEmployeeId()) + " does not exist.");
        }
        employees.put(employee.getEmployeeId(), employee);
        saveToDisk();
    }

    /** Removes the record, saves, and returns the deleted employee. */
    public Employee deleteById(int employeeId) throws EMSException {
        Employee removed = employees.remove(employeeId);
        if (removed == null) {
            throw new EMSException("Cannot delete: employee ID " + employeeId + " does not exist.");
        }
        saveToDisk();
        return removed;
    }

    /** Smallest free id above the current maximum. */
    public int nextEmployeeId() {
        return employees.keySet().stream().max(Integer::compareTo).orElse(1000) + 1;
    }

    public int count() {
        return employees.size();
    }

    // ---------- list and search operations ----------

    /** Fresh copy sorted by id: callers can never corrupt the store. */
    public List<Employee> findAll() {
        return employees.values().stream()
                .sorted(Comparator.comparingInt(Employee::getEmployeeId))
                .collect(Collectors.toList());
    }

    /** Partial, case-insensitive match on the employee name. */
    public List<Employee> findByName(String namePart) {
        return filter(e -> e.hasNamePart(namePart));
    }

    public List<Employee> findByDepartment(String departmentPart) {
        return filter(e -> matches(e.getDepartmentName(), departmentPart));
    }

    public List<Employee> findByDesignation(String designationPart) {
        return filter(e -> matches(e.getDesignation(), designationPart));
    }

    /** The single search engine behind every search path. */
    public List<Employee> filter(Predicate<Employee> condition) {
        return findAll().stream()
                .filter(condition)
                .collect(Collectors.toList());
    }

    /** Partial, case-insensitive text matching used by all search methods. */
    private static boolean matches(String value, String part) {
        if (part == null || part.trim().isEmpty()) {
            return true; // empty search box shows everyone
        }
        return value != null && value.toLowerCase().contains(part.trim().toLowerCase());
    }

    // ---------- Manageable<String id> bridge ----------

    @Override
    public void add(Employee record) throws EMSException {
        save(record);
    }

    @Override
    public void delete(String id) throws EMSException {
        deleteById(parseId(id));
    }

    @Override
    public Optional<Employee> findById(String id) {
        try {
            return findById(parseId(id));
        } catch (EMSException invalidId) {
            return Optional.empty();
        }
    }

    private static int parseId(String id) throws EMSException {
        String text = id == null ? "" : id.trim();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new EMSException("Employee ID must be a number (got '" + text + "').");
        }
    }
}
