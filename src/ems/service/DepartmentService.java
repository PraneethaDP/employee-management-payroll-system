package ems.service;

import ems.model.Department;
import ems.model.Employee;
import ems.repository.DepartmentRepository;
import ems.util.EMSException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for department management (service layer, Phase 7).
 *
 * The department screen talks only to this class. Deletions are guarded by the
 * employees' current department names, so a department that is still in use can
 * never be removed and leave employees pointing at nothing.
 */
public class DepartmentService {

    private final DepartmentRepository repository;
    private final EmployeeService employees;

    public DepartmentService(DepartmentRepository repository, EmployeeService employees) {
        this.repository = repository;
        this.employees = employees;
    }

    public List<Department> getAllDepartments() {
        return repository.all();
    }

    public Department byName(String name) {
        return repository.byName(name);
    }

    /** Employee count per department, used by the department table. */
    public int employeeCountOf(Department department) {
        return (int) employees.getAllEmployees().stream()
                .filter(e -> e.getDepartmentName().equalsIgnoreCase(department.getName()))
                .count();
    }

    public Department addDepartment(String name, String description) throws EMSException {
        return repository.add(name, description);
    }

    /** Applies new name/description to an existing department (id unchanged). */
    public Department updateDepartment(int departmentId, String name, String description)
            throws EMSException {
        Department stored = repository.findById(departmentId)
                .orElseThrow(() -> new EMSException("No department exists with ID " + departmentId + "."));
        stored.setName(name == null || name.trim().isEmpty() ? stored.getName() : name.trim());
        stored.setDescription(description == null ? "" : description.trim());
        repository.update(stored);
        return stored;
    }

    /** Deletes a department that no employee is assigned to. */
    public Department deleteDepartment(int departmentId) throws EMSException {
        Department stored = repository.findById(departmentId)
                .orElseThrow(() -> new EMSException("No department exists with ID " + departmentId + "."));
        List<String> namesInUse = employees.getAllEmployees().stream()
                .map(Employee::getDepartmentName)
                .collect(Collectors.toList());
        repository.delete(departmentId, namesInUse);
        return stored;
    }

    /** Partial, case-insensitive search on name and description. */
    public List<Department> searchDepartments(String part) {
        String needle = part == null ? "" : part.trim().toLowerCase();
        return repository.all().stream()
                .filter(d -> needle.isEmpty()
                        || d.getName().toLowerCase().contains(needle)
                        || d.getDescription().toLowerCase().contains(needle))
                .collect(Collectors.toList());
    }
}
