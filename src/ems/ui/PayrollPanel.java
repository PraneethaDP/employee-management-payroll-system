package ems.ui;

import ems.model.Payroll;
import ems.model.SalarySlip;
import ems.util.EMSException;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Admin page: payroll management (Phase 7).
 *
 * Generation (with optional extra allowance/deduction and attendance-based
 * adjustment), history views, slip display and slip export all call
 * PayrollService; BigDecimal figures are printed exactly as stored.
 */
public class PayrollPanel extends JPanel implements MainDashboard.Refreshable {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"Payroll ID", "Employee ID", "Employee Name",
            "Month", "Basic", "HRA", "DA", "Other Allow.", "Gross", "Deductions", "Net Salary"};

    private final transient AppContext context;
    private final JTextField employeeIdField = new JTextField(8);
    private final JComboBox<String> monthBox = new JComboBox<>(new String[]{
            "January", "February", "March", "April", "May", "June", "July", "August",
            "September", "October", "November", "December"});
    private final JTextField yearField = new JTextField(String.valueOf(LocalDate.now().getYear()), 6);
    private final JTextField extraAllowanceField = new JTextField("0", 8);
    private final JTextField extraDeductionField = new JTextField("0", 8);
    private final JCheckBox attendanceAdjusted = new JCheckBox("Attendance-based basic salary");
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public PayrollPanel(AppContext context) {
        this.context = context;
        setLayout(new BorderLayout(10, 10));
        setBackground(Theme.BACKGROUND);

        JPanel form = Theme.card();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        form.add(Theme.fieldLabel("Employee ID"));
        employeeIdField.setFont(Theme.BASE);
        form.add(employeeIdField);
        form.add(Theme.fieldLabel("Month"));
        monthBox.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        monthBox.setFont(Theme.BASE);
        form.add(monthBox);
        form.add(Theme.fieldLabel("Year"));
        yearField.setFont(Theme.BASE);
        form.add(yearField);
        form.add(Theme.fieldLabel("Extra allowance"));
        extraAllowanceField.setFont(Theme.BASE);
        form.add(extraAllowanceField);
        form.add(Theme.fieldLabel("Extra deduction"));
        extraDeductionField.setFont(Theme.BASE);
        form.add(extraDeductionField);
        attendanceAdjusted.setFont(Theme.BASE);
        form.add(attendanceAdjusted);

        JButton generateButton = new JButton("Generate Payroll");
        Theme.stylePrimaryButton(generateButton);
        generateButton.addActionListener(e -> onGenerate());
        JButton correctButton = new JButton("Correct Payroll");
        Theme.styleActionButton(correctButton, Theme.ACCENT);
        correctButton.addActionListener(e -> onCorrect());
        JButton historyButton = new JButton("View Payroll History");
        Theme.styleActionButton(historyButton, Theme.MUTED);
        historyButton.addActionListener(e -> refresh());
        JButton slipButton = new JButton("Generate Salary Slip");
        Theme.styleActionButton(slipButton, Theme.SUCCESS);
        slipButton.addActionListener(e -> onShowSlip());
        JButton exportButton = new JButton("Export Salary Slip");
        Theme.styleActionButton(exportButton, Theme.SUCCESS);
        exportButton.addActionListener(e -> onExportSlip());
        form.add(generateButton);
        form.add(correctButton);
        form.add(historyButton);
        form.add(slipButton);
        form.add(exportButton);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.add(Theme.title("Payroll Management"), BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);

        table.setRowHeight(24);
        table.setFont(Theme.BASE);
        table.getTableHeader().setFont(Theme.H2);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    private void onGenerate() {
        runPayrollAction(false);
    }

    private void onCorrect() {
        runPayrollAction(true);
    }

    /** Shared path for generation and authorized correction. */
    private void runPayrollAction(boolean correction) {
        try {
            int employeeId = UiUtil.parseInt(employeeIdField.getText(), "Employee ID");
            int year = UiUtil.parseInt(yearField.getText(), "Year");
            int month = monthBox.getSelectedIndex() + 1;
            double extraAllowance = UiUtil.parseMoney(extraAllowanceField.getText(), "Extra allowance");
            double extraDeduction = UiUtil.parseMoney(extraDeductionField.getText(), "Extra deduction");

            Payroll payroll = correction
                    ? context.payroll().correctPayroll(employeeId, year, month,
                            extraAllowance, extraDeduction, attendanceAdjusted.isSelected())
                    : context.payroll().generatePayroll(employeeId, year, month,
                            extraAllowance, extraDeduction, attendanceAdjusted.isSelected());
            UiUtil.showSuccess(this, (correction ? "Payroll corrected" : "Payroll generated")
                    + " for employee " + payroll.getEmployeeId() + " (" + payroll.getPayrollMonth()
                    + ").\nNet salary: " + payroll.getNetSalary().toPlainString());
            refresh();
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    /** Shows the full slip text of the selected employee+month in a dialog. */
    private void onShowSlip() {
        try {
            SalarySlip slip = slipForCurrentSelection();
            JTextArea area = new JTextArea(slip.generateSlipText());
            area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
            area.setEditable(false);
            javax.swing.JOptionPane.showMessageDialog(this, new JScrollPane(area),
                    "Salary Slip", javax.swing.JOptionPane.INFORMATION_MESSAGE);
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    /** Exports the slip to slips/SalarySlip_<id>_<month>.txt and reports the path. */
    private void onExportSlip() {
        try {
            SalarySlip slip = slipForCurrentSelection();
            Path exported = context.payroll().exportSalarySlip(slip);
            UiUtil.showSuccess(this, "Salary slip exported to:\n" + exported.toAbsolutePath());
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    private SalarySlip slipForCurrentSelection() throws EMSException {
        int employeeId = UiUtil.parseInt(employeeIdField.getText(), "Employee ID");
        int year = UiUtil.parseInt(yearField.getText(), "Year");
        int month = monthBox.getSelectedIndex() + 1;
        return context.payroll().generateSalarySlip(employeeId, year, month);
    }

    @Override
    public void refresh() {
        fillTable(context.payroll().getPayrollHistory());
    }

    private void fillTable(List<Payroll> records) {
        java.util.Map<Integer, String> names = new java.util.HashMap<>();
        for (ems.model.Employee e : context.employees().getAllEmployees()) {
            names.put(e.getEmployeeId(), e.getName());
        }
        model.setRowCount(0);
        for (Payroll p : records) {
            model.addRow(new Object[]{
                    p.getPayrollId(), p.getEmployeeId(),
                    names.getOrDefault(p.getEmployeeId(), "(removed employee)"),
                    p.getPayrollMonth().toString(),
                    p.getBasicSalary().toPlainString(), p.getHra().toPlainString(),
                    p.getDa().toPlainString(), p.getOtherAllowances().toPlainString(),
                    p.getGrossSalary().toPlainString(), p.getDeductions().toPlainString(),
                    p.getNetSalary().toPlainString()});
        }
    }
}
