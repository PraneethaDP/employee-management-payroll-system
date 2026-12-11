package ems.ui;

import ems.model.Attendance;
import ems.model.AttendanceSummary;
import ems.model.Employee;
import ems.model.Payroll;
import ems.model.UserSession;
import ems.util.EMSException;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Employee dashboard window (Phase 7).
 *
 * Employees see three pages - profile, their attendance and their payroll -
 * and every page is scoped to session.employeeId(), so an employee account
 * physically cannot read or change another employee's data: the admin panels
 * are never instantiated for this role.
 */
public class EmployeeDashboard extends MainDashboard {

    private static final long serialVersionUID = 1L;

    public EmployeeDashboard(AppContext context, UserSession session) {
        super("Employee", context, session);
        addPage("My Profile", new ProfilePanel(context, session));
        addPage("My Attendance", new MyAttendancePanel(context, session));
        addPage("My Payroll", new MyPayrollPanel(context, session));
    }

    /** Profile page: personal details plus the planned monthly salary parts. */
    private static final class ProfilePanel extends JPanel implements Refreshable {

        private static final long serialVersionUID = 1L;

        private final transient AppContext context;
        private final transient UserSession session;
        private final JLabel[] lines = new JLabel[9];

        ProfilePanel(AppContext context, UserSession session) {
            this.context = context;
            this.session = session;
            setLayout(new BorderLayout(10, 10));
            setBackground(Theme.BACKGROUND);
            add(Theme.title("My Profile"), BorderLayout.NORTH);

            JPanel cards = new JPanel(new GridLayout(0, 2, 16, 16));
            cards.setBackground(Theme.BACKGROUND);
            JPanel details = Theme.card();
            details.setLayout(new GridLayout(0, 1, 4, 4));
            for (int i = 0; i < lines.length; i++) {
                lines[i] = Theme.fieldLabel("");
                details.add(lines[i]);
            }
            JPanel salaryCard = Theme.card();
            salaryCard.setLayout(new GridLayout(0, 1, 4, 4));
            salaryCard.add(Theme.muted("Planned monthly salary parts"));
            salaryCard.add(new JLabel("Basic salary"));
            salaryCard.add(new JLabel("Allowances (HRA + DA + travel + medical)"));
            salaryCard.add(new JLabel("Deductions (PF + professional tax)"));
            salaryCard.add(new JLabel("Planned net salary"));
            salaryCard.add(Theme.muted("Values are shown on the right column of the details card."));
            cards.add(details);
            cards.add(salaryCard);
            add(cards, BorderLayout.CENTER);
            refresh();
        }

        @Override
        public void refresh() {
            Employee e = session.getEmployee();
            BigDecimal basic = e.basicSalaryAsMoney();
            BigDecimal allowances = e.calculateAllowances();
            BigDecimal deductions = e.calculateDeductions();
            BigDecimal net = e.calculateNetSalary();
            lines[0].setText("Employee ID : " + e.getEmployeeId());
            lines[1].setText("Name        : " + e.getName());
            lines[2].setText("Department  : " + e.getDepartmentName());
            lines[3].setText("Designation : " + e.getDesignation());
            lines[4].setText("Email       : " + e.getEmail());
            lines[5].setText("Phone       : " + e.getPhone());
            lines[6].setText("Basic salary: " + basic.toPlainString()
                    + "   Allowances: " + allowances.toPlainString()
                    + "   Deductions: " + deductions.toPlainString());
            lines[7].setText("Planned net : " + net.toPlainString());
            lines[8].setText("Joined on   : " + e.getJoiningDate());
        }
    }

    /** Attendance page: own monthly records and the attendance percentage. */
    private static final class MyAttendancePanel extends JPanel implements Refreshable {

        private static final long serialVersionUID = 1L;

        private final transient AppContext context;
        private final transient UserSession session;
        private final JComboBox<String> monthBox = new JComboBox<>(new String[]{
                "January", "February", "March", "April", "May", "June", "July", "August",
                "September", "October", "November", "December"});
        private final JTextField yearField =
                new JTextField(String.valueOf(LocalDate.now().getYear()), 6);
        private final DefaultTableModel model =
                new DefaultTableModel(new String[]{"Date", "Status"}, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return false;
                    }
                };
        private final JTable table = new JTable(model);
        private final JLabel summaryLabel = Theme.fieldLabel("");

        MyAttendancePanel(AppContext context, UserSession session) {
            this.context = context;
            this.session = session;
            setLayout(new BorderLayout(10, 10));
            setBackground(Theme.BACKGROUND);

            JPanel toolbar = Theme.card();
            toolbar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
            toolbar.add(Theme.fieldLabel("Month"));
            monthBox.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
            toolbar.add(monthBox);
            toolbar.add(Theme.fieldLabel("Year"));
            yearField.setFont(Theme.BASE);
            toolbar.add(yearField);
            JButton loadButton = new JButton("View My Attendance");
            Theme.stylePrimaryButton(loadButton);
            loadButton.addActionListener(e -> refresh());
            toolbar.add(loadButton);

            table.setRowHeight(24);
            table.setFont(Theme.BASE);
            table.getTableHeader().setFont(Theme.H2);

            JPanel top = new JPanel(new BorderLayout());
            top.setBackground(Theme.BACKGROUND);
            top.add(Theme.title("My Attendance"), BorderLayout.NORTH);
            top.add(toolbar, BorderLayout.CENTER);
            top.add(summaryLabel, BorderLayout.SOUTH);

            add(top, BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
            refresh();
        }

        @Override
        public void refresh() {
            try {
                int year = UiUtil.parseInt(yearField.getText(), "Year");
                YearMonth month = YearMonth.of(year, monthBox.getSelectedIndex() + 1);
                int employeeId = session.employeeId();
                List<Attendance> records =
                        context.attendance().getMonthlyAttendance(employeeId, month);
                AttendanceSummary summary =
                        context.attendance().getAttendanceSummary(employeeId, month);
                model.setRowCount(0);
                for (Attendance record : records) {
                    model.addRow(new Object[]{record.getDate().toString(),
                            record.getStatus().toString()});
                }
                summaryLabel.setText(String.format(
                        "Month %s: recorded %d day(s), present %d, absent %d, attendance %.2f%%.",
                        month, summary.getRecordedDays(), summary.getPresentDays(),
                        summary.getAbsentDays(), summary.getAttendancePercentage()));
            } catch (EMSException problem) {
                UiUtil.showProblem(this, problem);
            }
        }
    }

    /** Payroll page: own salary history plus slip display and export. */
    private static final class MyPayrollPanel extends JPanel implements Refreshable {

        private static final long serialVersionUID = 1L;

        private static final String[] COLUMNS = {"Month", "Basic", "Payable Basic", "HRA", "DA",
                "Other Allow.", "Gross", "Deductions", "Net Salary"};

        private final transient AppContext context;
        private final transient UserSession session;
        private final DefaultTableModel model =
                new DefaultTableModel(COLUMNS, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return false;
                    }
                };
        private final JTable table = new JTable(model);
        private final JLabel latestLabel = Theme.fieldLabel(
                "Latest payroll: none generated yet.");

        MyPayrollPanel(AppContext context, UserSession session) {

            this.context = context;
            this.session = session;
            setLayout(new BorderLayout(10, 10));
            setBackground(Theme.BACKGROUND);

            JPanel toolbar = Theme.card();
            toolbar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
            JButton viewButton = new JButton("View My Payroll History");
            Theme.stylePrimaryButton(viewButton);
            viewButton.addActionListener(e -> refresh());
            JButton slipButton = new JButton("View My Latest Salary Slip");
            Theme.styleActionButton(slipButton, Theme.SUCCESS);
            slipButton.addActionListener(e -> onShowSlip());
            JButton exportButton = new JButton("Export My Latest Salary Slip");
            Theme.styleActionButton(exportButton, Theme.ACCENT);
            exportButton.addActionListener(e -> onExportSlip());
            toolbar.add(viewButton);
            toolbar.add(slipButton);
            toolbar.add(exportButton);

            table.setRowHeight(24);
            table.setFont(Theme.BASE);
            table.getTableHeader().setFont(Theme.H2);

            JPanel top = new JPanel(new BorderLayout());
            top.setBackground(Theme.BACKGROUND);
            top.add(Theme.title("My Payroll"), BorderLayout.NORTH);
            top.add(toolbar, BorderLayout.CENTER);
            top.add(latestLabel, BorderLayout.SOUTH);

            add(top, BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
            refresh();
        }

        private Payroll latestPayroll() throws EMSException {
            List<Payroll> history =
                    context.payroll().getPayrollByEmployeeId(session.employeeId());
            if (history.isEmpty()) {
                throw new EMSException("No payroll record exists for your employee ID yet.");
            }
            return history.get(history.size() - 1);
        }

        private void onShowSlip() {
            try {
                Payroll latest = latestPayroll();
                ems.model.SalarySlip slip = context.payroll().generateSalarySlip(
                        session.employeeId(), latest.getPayrollMonth().getYear(),
                        latest.getPayrollMonth().getMonthValue());
                JTextArea area = new JTextArea(slip.generateSlipText());
                area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
                area.setEditable(false);
                JOptionPane.showMessageDialog(this, new JScrollPane(area), "Salary Slip",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (EMSException problem) {
                UiUtil.showProblem(this, problem);
            }
        }

        private void onExportSlip() {
            try {
                Payroll latest = latestPayroll();
                Path exported = context.payroll().exportSalarySlip(session.employeeId(),
                        latest.getPayrollMonth().getYear(),
                        latest.getPayrollMonth().getMonthValue());
                UiUtil.showSuccess(this, "Your salary slip was exported to:\n"
                        + exported.toAbsolutePath());
            } catch (EMSException problem) {
                UiUtil.showProblem(this, problem);
            }
        }

        @Override
        public void refresh() {
            List<Payroll> history =
                    context.payroll().getPayrollByEmployeeId(session.employeeId());
            model.setRowCount(0);
            for (Payroll p : history) {
                model.addRow(new Object[]{
                        p.getPayrollMonth().toString(),
                        p.getBasicSalary().toPlainString(),
                        p.getPayableBasicSalary().toPlainString(),
                        p.getHra().toPlainString(), p.getDa().toPlainString(),
                        p.getOtherAllowances().toPlainString(),
                        p.getGrossSalary().toPlainString(),
                        p.getDeductions().toPlainString(),
                        p.getNetSalary().toPlainString()});
            }
            if (history.isEmpty()) {
                latestLabel.setText("Latest payroll: none generated yet.");
            } else {
                Payroll latest = history.get(history.size() - 1);
                latestLabel.setText("Latest payroll (" + latest.getPayrollMonth()
                        + "): net salary " + latest.getNetSalary().toPlainString()
                        + (latest.isAttendanceAdjusted()
                                ? " (attendance adjusted, payable basic "
                                        + latest.getPayableBasicSalary().toPlainString() + ")"
                                : " (full basic salary)"));
            }
        }
    }
}
