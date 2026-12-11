package ems.ui;

import ems.model.Payroll;
import ems.model.UserSession;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Admin dashboard page (Phase 7): clean cards with the key figures.
 *
 * Every value comes from the services: employee count, department count,
 * present/absent counts for today, and the payroll summary of the current
 * month (record count plus the total net salary paid). refresh() recalculates
 * all cards, so the numbers are live whenever the page is opened.
 */
public class DashboardPanel extends JPanel implements MainDashboard.Refreshable {

    private static final long serialVersionUID = 1L;

    private final transient AppContext context;
    private final JLabel employeesValue = valueLabel();
    private final JLabel departmentsValue = valueLabel();
    private final JLabel presentValue = valueLabel();
    private final JLabel absentValue = valueLabel();
    private final JLabel payrollRecordsValue = valueLabel();
    private final JLabel payrollNetValue = valueLabel();
    private final javax.swing.table.DefaultTableModel recentModel =
            new javax.swing.table.DefaultTableModel(
                    new String[]{"Employee ID", "Name", "Department", "Joining Date"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable recentTable = new JTable(recentModel);

    public DashboardPanel(AppContext context, UserSession session) {
        this.context = context;
        setLayout(new BorderLayout(10, 10));
        setBackground(Theme.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BACKGROUND);
        header.add(Theme.title("Admin Dashboard"), BorderLayout.WEST);
        header.add(Theme.muted("Welcome back, " + session.getDisplayName()),
                BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(0, 3, 16, 16));
        cards.setBackground(Theme.BACKGROUND);
        cards.add(card("Total Employees", employeesValue, Theme.ACCENT));
        cards.add(card("Total Departments", departmentsValue, Theme.ACCENT));
        cards.add(card("Employees Present Today", presentValue, Theme.SUCCESS));
        cards.add(card("Employees Absent Today", absentValue, Theme.DANGER));
        cards.add(card("Payroll Records This Month", payrollRecordsValue, Theme.ACCENT));
        cards.add(card("Net Salary Paid This Month", payrollNetValue, Theme.SUCCESS));

        JPanel recentCard = Theme.card();
        recentCard.setLayout(new BorderLayout(6, 6));
        recentCard.add(Theme.muted("Recent Employee Registrations (latest joining dates)"),
                BorderLayout.NORTH);
        recentTable.setRowHeight(22);
        recentTable.setFont(Theme.SMALL);
        recentTable.getTableHeader().setFont(Theme.BASE);
        recentCard.add(new JScrollPane(recentTable), BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);
        add(recentCard, BorderLayout.SOUTH);
        refresh();
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel("0");
        label.setFont(Theme.BIG_NUMBER);
        label.setForeground(Theme.TEXT);
        return label;
    }

    private static JPanel card(String caption, JLabel value, Color accent) {
        JPanel panel = Theme.card();
        panel.setLayout(new BorderLayout(0, 6));
        JLabel captionLabel = Theme.muted(caption);
        value.setForeground(accent);
        panel.add(captionLabel, BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void refresh() {
        employeesValue.setText(String.valueOf(context.employees().getEmployeeCount()));
        departmentsValue.setText(String.valueOf(context.departments().getAllDepartments().size()));
        LocalDate today = LocalDate.now();
        presentValue.setText(String.valueOf(context.attendance().getPresentCountForDate(today)));
        absentValue.setText(String.valueOf(context.attendance().getAbsentCountForDate(today)));

        YearMonth month = YearMonth.from(today);
        List<Payroll> monthly = safeMonthlyPayroll(month);
        BigDecimal totalNet = BigDecimal.ZERO;
        for (Payroll payroll : monthly) {
            totalNet = totalNet.add(payroll.getNetSalary());
        }
        payrollRecordsValue.setText(String.valueOf(monthly.size()));
        payrollNetValue.setText(totalNet.toPlainString());

        // Recent registrations: newest joining dates first, at most five rows.
        recentModel.setRowCount(0);
        context.employees().getAllEmployees().stream()
                .sorted(java.util.Comparator.comparing(ems.model.Employee::getJoiningDate).reversed())
                .limit(5)
                .forEach(e -> recentModel.addRow(new Object[]{
                        e.getEmployeeId(), e.getName(), e.getDepartmentName(),
                        e.getJoiningDate().toString()}));
    }

    /** Month views validate the year; today's month is always valid. */
    private List<Payroll> safeMonthlyPayroll(YearMonth month) {
        try {
            return context.payroll().getMonthlyPayroll(month.getYear(), month.getMonthValue());
        } catch (ems.util.EMSException problem) {
            UiUtil.showError(this, problem.getMessage());
            return java.util.Collections.emptyList();
        }
    }
}
