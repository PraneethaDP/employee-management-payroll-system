package ems.model;

/**
 * The logged-in user (admin or employee) held by the GUI while a session is
 * open. It carries the role plus the matching account object, so every screen
 * can ask "who is logged in?" and "which employee id may this screen touch?"
 * without re-implementing any login logic.
 */
public class UserSession {

    public enum Role { ADMIN, EMPLOYEE }

    private final Role role;
    private final Admin admin;       // set for admins
    private final Employee employee; // set for employees

    private UserSession(Role role, Admin admin, Employee employee) {
        this.role = role;
        this.admin = admin;
        this.employee = employee;
    }

    public static UserSession adminOf(Admin admin) {
        return new UserSession(Role.ADMIN, admin, null);
    }

    public static UserSession employeeOf(Employee employee) {
        return new UserSession(Role.EMPLOYEE, null, employee);
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Employee getEmployee() {
        return employee;
    }

    /** Employee id of the session (admins have none). */
    public int employeeId() {
        return employee == null ? -1 : employee.getEmployeeId();
    }

    /** Shown in the top bar next to the logout button. */
    public String getDisplayName() {
        if (role == Role.ADMIN) {
            return "Admin: " + admin.getUsername();
        }
        return employee.getName() + " (#" + employee.getEmployeeId() + ")";
    }
}
