package ems.ui;

import ems.model.Department;
import ems.model.Employee;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.List;

/**
 * Add/update employee dialog (Phase 7).
 *
 * One dialog class serves both flows: showAdd() leaves every field empty and
 * lets the system pick the next free employee id; showUpdate() opens it
 * prefilled with the selected employee. All validation and saving happens in
 * EmployeeService; this class only collects field values and shows messages.
 */
public class EmployeeFormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient AppContext context;
    private final Employee existing;          // null when adding
    private final JTextField nameField = new JTextField(20);
    private final JTextField ageField = new JTextField(6);
    private final JTextField emailField = new JTextField(20);
    private final JTextField phoneField = new JTextField(16);
    private final JComboBox<String> departmentBox = new JComboBox<>();
    private final JTextField designationField = new JTextField(20);
    private final JTextField salaryField = new JTextField(12);
    private final JTextField joiningField = new JTextField(12); // yyyy-MM-dd

    private boolean saved = false;

    private EmployeeFormDialog(Component owner, AppContext context, Employee existing) {
        super((java.awt.Frame) null, existing == null ? "Add Employee" : "Update Employee", true);
        this.context = context;
        this.existing = existing;
        setLayout(new BorderLayout());

        List<String> departmentNames = context.departmentNames();
        for (String name : departmentNames) {
            departmentBox.addItem(name);
        }

        JPanel form = Theme.card();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        if (existing != null) {
            addRow(form, gbc, row++, "Employee ID (cannot change)",
                    new JLabel(String.valueOf(existing.getEmployeeId())));
        } else {
            addRow(form, gbc, row++, "Employee ID",
                    new JLabel("generated automatically"));
        }
        addInput(form, gbc, row++, "Name", nameField, existing == null ? "" : existing.getName());
        addInput(form, gbc, row++, "Age (18-65)", ageField,
                existing == null ? "" : String.valueOf(existing.getAge()));
        addInput(form, gbc, row++, "Email", emailField,
                existing == null ? "" : existing.getEmail());
        addInput(form, gbc, row++, "Phone", phoneField,
                existing == null ? "" : existing.getPhone());
        gbc.gridx = 0; gbc.gridy = row;
        form.add(Theme.fieldLabel("Department"), gbc);
        gbc.gridx = 1;
        if (existing != null) {
            departmentBox.setSelectedItem(existing.getDepartmentName());
        }
        departmentBox.setFont(Theme.BASE);
        form.add(departmentBox, gbc);
        row++;
        addInput(form, gbc, row++, "Designation", designationField,
                existing == null ? "" : existing.getDesignation());
        addInput(form, gbc, row++, "Basic Salary", salaryField,
                existing == null ? "" : String.valueOf(existing.getBasicSalary()));
        addInput(form, gbc, row++, "Joining Date (yyyy-MM-dd)", joiningField,
                existing == null ? LocalDate.now().toString() : existing.getJoiningDate().toString());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setBackground(Theme.CARD);
        JButton save = new JButton(existing == null ? "Add Employee" : "Save Changes");
        Theme.stylePrimaryButton(save);
        save.addActionListener(e -> onSave());
        JButton cancel = new JButton("Cancel");
        Theme.styleActionButton(cancel, Theme.MUTED);
        cancel.addActionListener(e -> dispose());
        buttons.add(save);
        buttons.add(cancel);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    private static void addRow(JPanel form, GridBagConstraints gbc, int row,
                               String label, Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(Theme.fieldLabel(label), gbc);
        gbc.gridx = 1;
        form.add(field, gbc);
    }

    private static void addInput(JPanel form, GridBagConstraints gbc, int row,
                                 String label, JTextField field, String value) {
        field.setText(value);
        field.setFont(Theme.BASE);
        addRow(form, gbc, row, label, field);
    }

    private void onSave() {
        try {
            Department department = context.departments()
                    .byName((String) departmentBox.getSelectedItem());
            if (department == null) {
                UiUtil.showError(this, "Please select a department.");
                return;
            }
            int age = UiUtil.parseInt(ageField.getText(), "Age");
            double salary = UiUtil.parseMoney(salaryField.getText(), "Basic salary");
            LocalDate joining = UiUtil.parseDate(joiningField.getText(), "Joining date");

            if (existing == null) {
                Employee created = context.employees().addEmployee(
                        nameField.getText(), age, emailField.getText(), phoneField.getText(),
                        department, designationField.getText(), salary, joining);
                UiUtil.showSuccess(this, "Employee registered successfully with ID "
                        + created.getEmployeeId() + ".");
            } else {
                context.employees().updateEmployee(existing.getEmployeeId(),
                        nameField.getText(), age, emailField.getText(), phoneField.getText(),
                        department, designationField.getText(), salary);
                UiUtil.showSuccess(this, "Employee " + existing.getEmployeeId()
                        + " updated successfully.");
            }
            saved = true;
            dispose();
        } catch (ems.util.EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    /** Opens the dialog for a new employee; true when the record was saved. */
    public static boolean showAdd(Component owner, AppContext context) {
        EmployeeFormDialog dialog = new EmployeeFormDialog(owner, context, null);
        dialog.setVisible(true);
        return dialog.saved;
    }

    /** Opens the dialog prefilled with the selected employee; true when saved. */
    public static boolean showUpdate(Component owner, AppContext context, Employee existing) {
        EmployeeFormDialog dialog = new EmployeeFormDialog(owner, context, existing);
        dialog.setVisible(true);
        return dialog.saved;
    }
}
