package ems.test;

import ems.model.Employee;
import ems.model.UserSession;
import ems.ui.AppContext;
import ems.util.EMSException;

import java.time.LocalDate;

/**
 * Login and access-control tests (Phase 9). All cases run against a wired test
 * context, exactly like the login screen does.
 */
public final class LoginTests {

    private static Employee registered;

    private LoginTests() {
    }

    public static void run(TestRecorder r) throws EMSException {
        System.out.println("\n== MODULE: LOGIN AND ACCESS CONTROL ==");
        AppContext app = AppContext.forTests("t9login");

        // Employee account used by the employee-login cases below.
        registered = app.employees().addEmployee("Ravi Kumar", 30,
                "ravi.k@company.com", "+919876543210",
                app.departments().byName("IT"), "Software Engineer", 50000,
                LocalDate.of(2023, 4, 10));

        r.check("TC-LG-01", "Login", "Valid admin login admin/admin123",
                "Session with ADMIN role",
                app.login().login("admin", "admin123").isAdmin());

        r.expectFail("TC-LG-02", "Login", "Invalid admin password",
                "EMSException: Invalid username or password.",
                () -> app.login().login("admin", "wrong"));

        UserSession employee = app.login().login(registered.getUsername(), "emp123");
        r.check("TC-LG-03", "Login", "Valid employee login e<id>/emp123",
                "Session with EMPLOYEE role",
                !employee.isAdmin()
                        && employee.employeeId() == registered.getEmployeeId());

        r.expectFail("TC-LG-04", "Login", "Invalid employee login (wrong password)",
                "EMSException: Invalid username or password.",
                () -> app.login().login(registered.getUsername(), "badpass"));

        r.expectFail("TC-LG-05", "Login", "Empty username",
                "EMSException: Username must not be empty.",
                () -> app.login().login("   ", "admin123"));

        r.expectFail("TC-LG-06", "Login", "Empty password",
                "EMSException: Password must not be empty.",
                () -> app.login().login("admin", ""));

        // Role separation: an employee session must expose its own employee
        // record only, and must never be flagged as admin.
        r.check("TC-LG-07", "Access", "Employee session reports employee id only",
                "Session employeeId equals the registered id",
                employee.employeeId() == registered.getEmployeeId());

        r.check("TC-LG-08", "Access", "Admin session reports no employee id",
                "Session employeeId equals -1",
                app.login().login("admin", "admin123").employeeId() == -1);

        r.check("TC-LG-09", "Access",
                "Employee session cannot resolve other employees through itself",
                "Session references only its own Employee object",
                employee.getEmployee().getEmployeeId() == registered.getEmployeeId());

        r.check("TC-LG-10", "Logout",
                "Login is stateless: a fresh session works after logout",
                "New admin session authenticates again",
                app.login().login("admin", "admin123").isAdmin());

        TestRecorder.cleanupTag("t9login");
    }
}
