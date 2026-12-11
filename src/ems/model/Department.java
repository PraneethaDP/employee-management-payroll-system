package ems.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * A department of the company (model class).
 *
 * Employees keep a Department object, not a plain string, so a department also
 * carries its id and description wherever the employee goes, and renaming logic
 * has one home. equals/hashCode compare departments by name (case-insensitive),
 * because "HR" and "hr" are the same department for the dashboard statistics.
 */
public class Department implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int departmentId;
    private String name;
    private String description;

    public Department(int departmentId, String name, String description) {
        this.departmentId = departmentId;
        this.name = name;
        this.description = description;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Department)) return false;
        Department that = (Department) other;
        return name != null && name.equalsIgnoreCase(that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name == null ? null : name.toLowerCase());
    }

    @Override
    public String toString() {
        return name + " (" + description + ")";
    }
}
