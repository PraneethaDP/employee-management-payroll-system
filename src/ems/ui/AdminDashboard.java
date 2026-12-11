package ems.ui;

import ems.model.UserSession;

/**
 * Admin dashboard window (Phase 7).
 *
 * Builds the admin pages from the shared AppContext and registers them in the
 * sidebar: dashboard, employee management, attendance management, payroll
 * management and department management, plus logout in the top bar. It adds no
 * logic of its own - that keeps this class a pure composition root.
 */
public class AdminDashboard extends MainDashboard {

    private static final long serialVersionUID = 1L;

    public AdminDashboard(AppContext context, UserSession session) {
        super("Admin", context, session);
        addPage("Dashboard", new DashboardPanel(context, session));
        addPage("Employee Management", new EmployeePanel(context));
        addPage("Attendance Management", new AttendancePanel(context));
        addPage("Payroll Management", new PayrollPanel(context));
        addPage("Department Management", new DepartmentPanel(context));
    }
}
