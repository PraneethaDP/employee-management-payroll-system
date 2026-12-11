package ems.ui;

import ems.model.Attendance;
import ems.model.AttendanceSummary;
import ems.model.Employee;
import ems.util.EMSException;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin page: attendance management (Phase 7).
 *
 * Marking, updating and reporting all call AttendanceService. Marking the same
 * employee and date again corrects that record (service behavior), so the
 * "Mark" and "Update" buttons share one path and both save permanently.
 */
public class AttendancePanel extends JPanel implements MainDashboard.Refreshable {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"Employee ID", "Employee Name",
            "Attendance Date", "Attendance Status"};

    private final transient AppContext context;
    private final JTextField employeeIdField = new JTextField(8);
    private final JTextField dateField = new JTextField(10); // yyyy-MM-dd
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{"PRESENT", "ABSENT"});
    private final JComboBox<String> monthBox = new JComboBox<>(new String[]{
            "January", "February", "March", "April", "May", "June", "July", "August",
            "September", "October", "November", "December"});
    private final JTextField yearField = new JTextField(String.valueOf(LocalDate.now().getYear()), 6);
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public AttendancePanel(AppContext context) {
        this.context = context;
        setLayout(new BorderLayout(10, 10));
        setBackground(Theme.BACKGROUND);

        JPanel form = Theme.card();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        form.add(Theme.fieldLabel("Employee ID"));
        employeeIdField.setFont(Theme.BASE);
        form.add(employeeIdField);
        form.add(Theme.fieldLabel("Date (yyyy-MM-dd)"));
        dateField.setFont(Theme.BASE);
        dateField.setText(LocalDate.now().toString());
        form.add(dateField);
        form.add(Theme.fieldLabel("Status"));
        statusBox.setFont(Theme.BASE);
        form.add(statusBox);

        JButton markButton = new JButton("Mark Attendance");
        Theme.stylePrimaryButton(markButton);
        markButton.addActionListener(e -> onMark());
        JButton updateButton = new JButton("Update Attendance");
        Theme.styleActionButton(updateButton, Theme.ACCENT);
        updateButton.addActionListener(e -> onMark());
        JButton viewButton = new JButton("View Attendance");
        Theme.styleActionButton(viewButton, Theme.MUTED);
        viewButton.addActionListener(e -> refresh());
        JButton viewEmployeeButton = new JButton("View Employee Records");
        Theme.styleActionButton(viewEmployeeButton, Theme.MUTED);
        viewEmployeeButton.addActionListener(e -> onViewOneEmployee());
        form.add(markButton);
        form.add(updateButton);
        form.add(viewButton);
        form.add(viewEmployeeButton);

        JPanel report = Theme.card();
        report.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        report.add(Theme.fieldLabel("Monthly report:"));
        monthBox.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        monthBox.setFont(Theme.BASE);
        report.add(monthBox);
        yearField.setFont(Theme.BASE);
        report.add(yearField);
        JButton reportButton = new JButton("Show Monthly Attendance");
        Theme.styleActionButton(reportButton, Theme.SUCCESS);
        reportButton.addActionListener(e -> onMonthlyReport());
        report.add(reportButton);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.add(Theme.title("Attendance Management"), BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);
        top.add(report, BorderLayout.SOUTH);

        table.setRowHeight(24);
        table.setFont(Theme.BASE);
        table.getTableHeader().setFont(Theme.H2);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    /** Mark or correct one day: both buttons use this path. */
    private void onMark() {
        try {
            int employeeId = UiUtil.parseInt(employeeIdField.getText(), "Employee ID");
            LocalDate date = UiUtil.parseDate(dateField.getText(), "Attendance date");
            Attendance.Status status = statusBox.getSelectedItem().equals("PRESENT")
                    ? Attendance.Status.PRESENT : Attendance.Status.ABSENT;
            Attendance stored = context.attendance().markAttendance(employeeId, date, status);
            UiUtil.showSuccess(this, "Attendance saved: employee " + stored.getEmployeeId()
                    + " on " + stored.getDate() + " marked " + stored.getStatus() + ".");
            refresh();
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    /** Shows every marked day of the employee whose ID is in the field. */
    private void onViewOneEmployee() {
        try {
            int employeeId = UiUtil.parseInt(employeeIdField.getText(), "Employee ID");
            List<Attendance> records =
                    context.attendance().getAllAttendanceOfEmployee(employeeId);
            fillTable(records);
            if (records.isEmpty()) {
                UiUtil.showInfo(this, "Attendance",
                        "No attendance records exist yet for employee " + employeeId + ".");
            }
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    /** Loads one month across all employees plus per-employee summaries. */
    private void onMonthlyReport() {
        try {
            int year = UiUtil.parseInt(yearField.getText(), "Year");
            int month = monthBox.getSelectedIndex() + 1;
            YearMonth period = YearMonth.of(year, month);

            List<Attendance> records = context.attendance().getRecordsForMonth(period);
            fillTable(records);

            StringBuilder text = new StringBuilder("Monthly attendance statistics for "
                    + period + ":\n");
            for (AttendanceSummary summary : context.attendance().getMonthlySummaries(period)) {
                text.append(String.format("  Employee %d - recorded %d day(s), present %d, absent %d, attendance %.2f%%%n",
                        summary.getEmployeeId(), summary.getRecordedDays(),
                        summary.getPresentDays(), summary.getAbsentDays(),
                        summary.getAttendancePercentage()));
            }
            UiUtil.showInfo(this, "Monthly Attendance Report", text.toString());
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    @Override
    public void refresh() {
        fillTable(context.attendance().getAllRecords());
    }

    /** Builds ID -> name lookup so the table can show employee names. */
    private Map<Integer, String> employeeNames() {
        Map<Integer, String> names = new HashMap<>();
        for (Employee employee : context.employees().getAllEmployees()) {
            names.put(employee.getEmployeeId(), employee.getName());
        }
        return names;
    }

    private void fillTable(List<Attendance> records) {
        Map<Integer, String> names = employeeNames();
        model.setRowCount(0);
        for (Attendance record : records) {
            model.addRow(new Object[]{
                    record.getEmployeeId(),
                    names.getOrDefault(record.getEmployeeId(), "(removed employee)"),
                    record.getDate().toString(),
                    record.getStatus().toString()});
        }
    }
}
