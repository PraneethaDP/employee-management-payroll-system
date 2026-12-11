package ems.ui;

import ems.model.Department;
import ems.util.EMSException;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Admin page: department management (Phase 7).
 *
 * Add/update/delete/search call DepartmentService; the table also shows how
 * many employees are assigned to each department, and deletion of a department
 * still in use is refused by the service with a clear message.
 */
public class DepartmentPanel extends JPanel implements MainDashboard.Refreshable {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"Department ID", "Name", "Description",
            "Assigned Employees"};

    private final transient AppContext context;
    private final JTextField nameField = new JTextField(14);
    private final JTextField descriptionField = new JTextField(18);
    private final JTextField searchField = new JTextField(12);
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public DepartmentPanel(AppContext context) {
        this.context = context;
        setLayout(new BorderLayout(10, 10));
        setBackground(Theme.BACKGROUND);

        JPanel form = Theme.card();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        form.add(Theme.fieldLabel("Name"));
        nameField.setFont(Theme.BASE);
        form.add(nameField);
        form.add(Theme.fieldLabel("Description"));
        descriptionField.setFont(Theme.BASE);
        form.add(descriptionField);

        JButton addButton = new JButton("Add Department");
        Theme.stylePrimaryButton(addButton);
        addButton.addActionListener(e -> onAdd());
        JButton updateButton = new JButton("Update Department");
        Theme.styleActionButton(updateButton, Theme.ACCENT);
        updateButton.addActionListener(e -> onUpdateSelected());
        JButton deleteButton = new JButton("Delete Department");
        Theme.styleActionButton(deleteButton, Theme.DANGER);
        deleteButton.addActionListener(e -> onDeleteSelected());
        JButton viewButton = new JButton("View Departments");
        Theme.styleActionButton(viewButton, Theme.MUTED);
        viewButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });
        form.add(addButton);
        form.add(updateButton);
        form.add(deleteButton);
        form.add(viewButton);
        form.add(new JLabel(" "));
        searchField.setFont(Theme.BASE);
        form.add(searchField);
        JButton searchButton = new JButton("Search");
        Theme.styleActionButton(searchButton, Theme.SUCCESS);
        searchButton.addActionListener(e -> onSearch());
        form.add(searchButton);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Theme.BACKGROUND);
        top.add(Theme.title("Department Management"), BorderLayout.NORTH);
        top.add(form, BorderLayout.CENTER);

        table.setRowHeight(24);
        table.setFont(Theme.BASE);
        table.getTableHeader().setFont(Theme.H2);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    private void onAdd() {
        try {
            Department created = context.departments()
                    .addDepartment(nameField.getText(), descriptionField.getText());
            UiUtil.showSuccess(this, "Department '" + created.getName()
                    + "' added with ID " + created.getDepartmentId() + ".");
            nameField.setText("");
            descriptionField.setText("");
            refresh();
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    private void onUpdateSelected() {
        Department selected = selectedDepartment();
        if (selected == null) {
            UiUtil.showError(this, "Please select a department row in the table first.");
            return;
        }
        try {
            String name = nameField.getText().trim();
            context.departments().updateDepartment(selected.getDepartmentId(),
                    name.isEmpty() ? selected.getName() : name,
                    descriptionField.getText());
            UiUtil.showSuccess(this, "Department " + selected.getDepartmentId()
                    + " updated successfully.");
            refresh();
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    private void onDeleteSelected() {
        Department selected = selectedDepartment();
        if (selected == null) {
            UiUtil.showError(this, "Please select a department row in the table first.");
            return;
        }
        int answer = javax.swing.JOptionPane.showConfirmDialog(this,
                "Delete department '" + selected.getName() + "'?",
                "Confirm Deletion", javax.swing.JOptionPane.YES_NO_OPTION,
                javax.swing.JOptionPane.WARNING_MESSAGE);
        if (answer != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.departments().deleteDepartment(selected.getDepartmentId());
            UiUtil.showSuccess(this, "Department '" + selected.getName() + "' deleted.");
            refresh();
        } catch (EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    private void onSearch() {
        fillTable(context.departments().searchDepartments(searchField.getText()));
    }

    private Department selectedDepartment() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int id = (Integer) model.getValueAt(row, 0);
        return context.departments().getAllDepartments().stream()
                .filter(d -> d.getDepartmentId() == id)
                .findFirst().orElse(null);
    }

    @Override
    public void refresh() {
        fillTable(context.departments().getAllDepartments());
    }

    private void fillTable(List<Department> departments) {
        model.setRowCount(0);
        for (Department department : departments) {
            model.addRow(new Object[]{
                    department.getDepartmentId(), department.getName(),
                    department.getDescription(),
                    context.departments().employeeCountOf(department)});
        }
    }
}
