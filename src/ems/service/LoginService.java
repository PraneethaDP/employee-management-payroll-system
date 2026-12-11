package ems.service;

import ems.model.Admin;
import ems.model.Employee;
import ems.model.UserSession;
import ems.repository.AdminRepository;
import ems.util.EMSException;
import ems.util.ValidationUtil;

/**
 * Role-based login (service layer, Phase 7).
 *
 * One method for the login screen: validate that the fields are filled, try
 * the admin accounts, then the employee accounts, and return the matching
 * UserSession. Passwords are never printed or stored by this class; they are
 * only compared through the model's authenticate() method, and the same
 * "Invalid username or password." message appears for unknown users and wrong
 * passwords alike (no hint about which part was wrong).
 */
public class LoginService {

    private final AdminRepository admins;
    private final EmployeeService employees;

    public LoginService(AdminRepository admins, EmployeeService employees) {
        this.admins = admins;
        this.employees = employees;
    }

    public UserSession login(String username, String password) throws EMSException {
        String user = ValidationUtil.requireText(username, "Username");
        String pass = ValidationUtil.requireText(password, "Password");

        Admin admin = admins.authenticate(user, pass);
        if (admin != null) {
            return UserSession.adminOf(admin);
        }

        Employee employee = employees.findEmployeeByUsername(user);
        if (employee != null && employee.authenticate(user, pass)) {
            return UserSession.employeeOf(employee);
        }

        throw new EMSException("Invalid username or password.");
    }
}
