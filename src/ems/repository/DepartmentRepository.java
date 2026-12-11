package ems.repository;

import ems.model.Department;
import ems.util.CompanyDepartments;
import ems.util.EMSException;
import ems.util.FileStorageUtil;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Permanent storage for the department catalog (repository layer, Phase 4).
 *
 * data/departments.dat keeps the departments. On first start the file is
 * missing or empty, and the five standard departments from
 * CompanyDepartments.defaults() are written ONCE. After that the file is the
 * single source of truth: changes made later (rename, description, new
 * department) survive restarts because every mutation saves immediately.
 */
public class DepartmentRepository {

    private final Path dataFile;
    private final List<Department> departments = new ArrayList<>();

    public DepartmentRepository() throws EMSException {
        this(FileStorageUtil.dataFile(FileStorageUtil.DEPARTMENTS_FILE));
    }

    /** Test constructor with its own data file. */
    public DepartmentRepository(Path dataFile) throws EMSException {
        this.dataFile = dataFile;
        loadFromDisk();
        if (departments.isEmpty()) {
            seedDefaults();
        }
    }

    private void loadFromDisk() {
        try {
            List<Department> saved = FileStorageUtil.loadList(dataFile, Department.class);
            departments.clear();
            for (Department department : saved) {
                departments.add(department); // file order is trusted; ids stay as saved
            }
        } catch (EMSException e) {
            System.out.println("WARNING while loading departments: " + e.getMessage());
        }
    }

    private void seedDefaults() throws EMSException {
        departments.clear();
        departments.addAll(CompanyDepartments.defaults());
        saveToDisk();
    }

    private void saveToDisk() throws EMSException {
        FileStorageUtil.saveList(dataFile, sortedCopy());
    }

    // ---------- operations ----------

    public List<Department> all() {
        return sortedCopy();
    }

    private List<Department> sortedCopy() {
        return departments.stream()
                .sorted(Comparator.comparing(Department::getDepartmentId))
                .collect(Collectors.toList());
    }

    public Optional<Department> findById(int departmentId) {
        return departments.stream()
                .filter(d -> d.getDepartmentId() == departmentId)
                .findFirst();
    }

    /** Case-insensitive lookup by exact name; partial names are not accepted. */
    public Optional<Department> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return departments.stream()
                .filter(d -> d.getName().equalsIgnoreCase(name.trim()))
                .findFirst();
    }

    public Department byName(String name) {
        return findByName(name).orElse(null);
    }

    /** Adds a department with a fresh id and saves permanently. */
    public Department add(String name, String description) throws EMSException {
        String cleanName = name == null ? "" : name.trim();
        if (cleanName.isEmpty()) {
            throw new EMSException("Department name must not be empty.");
        }
        if (findByName(cleanName).isPresent()) {
            throw new EMSException("Department '" + cleanName + "' already exists.");
        }
        int nextId = departments.stream().mapToInt(Department::getDepartmentId).max().orElse(0) + 1;
        Department department = new Department(nextId, cleanName, description == null ? "" : description.trim());
        departments.add(department);
        saveToDisk();
        return department;
    }

    /** Applies changes (name/description) of an existing department and saves. */
    public void update(Department department) throws EMSException {
        Optional<Department> stored = department == null ? Optional.empty()
                : findById(department.getDepartmentId());
        if (department == null || stored.isEmpty()) {
            throw new EMSException("Cannot update: department ID "
                    + (department == null ? "?" : department.getDepartmentId()) + " does not exist.");
        }
        departments.set(departments.indexOf(stored.get()), department);
        saveToDisk();
    }

    /**
     * Deletes a department only while no employee uses it. Employees pass
     * their department names through the service layer (Phase 3), which calls
     * this guard, so the data can never point to a department that vanished.
     */
    public void delete(int departmentId, List<String> departmentNamesInUse) throws EMSException {
        Department stored = findById(departmentId)
                .orElseThrow(() -> new EMSException("Cannot delete: department ID "
                        + departmentId + " does not exist."));
        boolean inUse = departmentNamesInUse != null && departmentNamesInUse.stream()
                .anyMatch(name -> name != null && name.equalsIgnoreCase(stored.getName()));
        if (inUse) {
            throw new EMSException("Department '" + stored.getName()
                    + "' cannot be deleted: employees are still assigned to it.");
        }
        departments.remove(stored);
        saveToDisk();
    }
}
