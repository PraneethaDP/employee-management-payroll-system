package ems.ui;

import ems.model.Employee;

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
import java.util.List;

/**
 * Admin page: employee management (Phase 7).
 *
 * Every action goes straight to EmployeeService - the panel holds no business
 * rules. The JTable refreshes after add/update/delete/search, deletion asks
 * for confirmation first, and every validation error arrives as an EMSException
 * that is shown in a JOptionPane by UiUtil.
 */
public class EmployeePanel extends JPanel implements MainDashboard.Refreshable {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS =
            {"Employee ID", "Name", "Department", "Designation", "Email", "Phone",
                    "Salary", "Joining Date"};

    private final transient AppContext context;
    private final DefaultTableModel model =
            new DefaultTableModel(COLUMNS, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField(16);
    private final JComboBox<String> searchBy = new JComboBox<>(
            new String[]{"Name", "Employee ID", "Department", "Designation"});

    public EmployeePanel(AppContext context) {
        this.context = context;
        setLayout(new BorderLayout(10, 10));
        setBackground(Theme.BACKGROUND);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        toolbar.setBackground(Theme.BACKGROUND);
        JButton addButton = new JButton("Add Employee");
        Theme.stylePrimaryButton(addButton);
        addButton.addActionListener(e -> {
            if (EmployeeFormDialog.showAdd(this, context)) {
                refresh();
            }
        });
        JButton updateButton = new JButton("Update Employee");
        Theme.styleActionButton(updateButton, Theme.ACCENT);
        updateButton.addActionListener(e -> onUpdateSelected());
        JButton deleteButton = new JButton("Delete Employee");
        Theme.styleActionButton(deleteButton, Theme.DANGER);
        deleteButton.addActionListener(e -> onDeleteSelected());
        JButton viewButton = new JButton("View Employees");
        Theme.styleActionButton(viewButton, Theme.MUTED);
        viewButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });
        toolbar.add(addButton);
        toolbar.add(updateButton);
        toolbar.add(deleteButton);
        toolbar.add(viewButton);
        toolbar.add(new JLabel(" "));
        toolbar.add(searchBy);
        searchField.setFont(Theme.BASE);
        toolbar.add(searchField);
        JButton searchButton = new JButton("Search");
        Theme.styleActionButton(searchButton, Theme.SUCCESS);
        searchButton.addActionListener(e -> onSearch());
        toolbar.add(searchButton);

        table.setRowHeight(24);
        table.setFont(Theme.BASE);
        table.getTableHeader().setFont(Theme.H2);
        JScrollPane scroll = new JScrollPane(table);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BACKGROUND);
        header.add(Theme.title("Employee Management"), BorderLayout.WEST);

        add(header, BorderLayout.NORTH);
        add(toolbar, BorderLayout.BEFORE_FIRST_LINE);
        add(scroll, BorderLayout.CENTER);
        refresh();
    }

    private void onUpdateSelected() {
        Employee selected = selectedEmployee();
        if (selected == null) {
            UiUtil.showError(this, "Please select an employee row in the table first.");
            return;
        }
        if (EmployeeFormDialog.showUpdate(this, context, selected)) {
            refresh();
        }
    }

    private void onDeleteSelected() {
        Employee selected = selectedEmployee();
        if (selected == null) {
            UiUtil.showError(this, "Please select an employee row in the table first.");
            return;
        }
        int answer = javax.swing.JOptionPane.showConfirmDialog(this,
                "Delete employee " + selected.getEmployeeId() + " - " + selected.getName()
                        + "?\nAttendance and payroll history of this employee will also be removed.",
                "Confirm Deletion", javax.swing.JOptionPane.YES_NO_OPTION,
                javax.swing.JOptionPane.WARNING_MESSAGE);
        if (answer != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        try {
            context.employees().deleteEmployee(selected.getEmployeeId());
            UiUtil.showSuccess(this, "Employee " + selected.getEmployeeId()
                    + " deleted successfully.");
            refresh();
        } catch (ems.util.EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    private void onSearch() {
        String text = searchField.getText().trim();
        try {
            List<Employee> results;
            if (text.isEmpty()) {
                results = context.employees().getAllEmployees();
            } else if (searchBy.getSelectedItem().equals("Employee ID")) {
                int id = UiUtil.parseInt(text, "Employee ID");
                results = context.employees().findEmployeeById(id)
                        .map(java.util.Collections::singletonList)
                        .orElseGet(java.util.Collections::emptyList);
            } else if (searchBy.getSelectedItem().equals("Department")) {
                results = context.employees().searchEmployeesByDepartment(text);
            } else if (searchBy.getSelectedItem().equals("Designation")) {
                results = context.employees().searchEmployeesByDesignation(text);
            } else {
                results = context.employees().searchEmployeesByName(text);
            }
            fillTable(results);
            if (results.isEmpty()) {
                UiUtil.showInfo(this, "Search", "No employees matched your search.");
            }
        } catch (ems.util.EMSException problem) {
            UiUtil.showProblem(this, problem);
        }
    }

    private Employee selectedEmployee() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int id = (Integer) model.getValueAt(row, 0);
        return context.employees().findEmployeeById(id).orElse(null);
    }

    /** Reloads every employee into the table (also the empty-list message path). */
    @Override
    public void refresh() {
        fillTable(context.employees().getAllEmployees());
    }

    private void fillTable(List<Employee> employees) {
        model.setRowCount(0);
        for (Employee e : employees) {
            model.addRow(new Object[]{
                    e.getEmployeeId(), e.getName(), e.getDepartmentName(), e.getDesignation(),
                    e.getEmail(), e.getPhone(), String.format("%.2f", e.getBasicSalary()),
                    e.getJoiningDate().toString()});
        }
    }
}
