package ems.ui;

import ems.model.UserSession;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared chrome for both dashboards (Phase 7).
 *
 * Provides the professional layout skeleton so subclasses only decide WHICH
 * pages exist: a dark navigation sidebar on the left (GridLayout of buttons),
 * a colored top bar with the application title, the logged-in user and a
 * logout button, and a CardLayout center that swaps pages without opening
 * new windows. Subclasses call addPage(...) with the panels they built from
 * the shared AppContext.
 */
public abstract class MainDashboard extends JFrame {

    private static final long serialVersionUID = 1L;

    /** One sidebar entry: the label and the page it shows. */
    protected static final class NavPage {
        final String label;
        final JPanel panel;

        NavPage(String label, JPanel panel) {
            this.label = label;
            this.panel = panel;
        }
    }

    protected final transient AppContext context;
    private final transient UserSession session;
    private final transient List<NavPage> pages = new ArrayList<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel center = new JPanel(cards);
    private final JPanel sidebar = new JPanel(new GridLayout(0, 1, 0, 4));
    private final transient List<JButton> navButtons = new ArrayList<>();

    protected MainDashboard(String roleTitle, AppContext context, UserSession session) {
        super("Employee Management System - " + roleTitle);
        this.context = context;
        this.session = session;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        setMinimumSize(new java.awt.Dimension(900, 560));

        sidebar.setBackground(Theme.SIDEBAR);
        center.setBackground(Theme.BACKGROUND);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.TOPBAR);
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        JLabel title = new JLabel("EMPLOYEE MANAGEMENT AND PAYROLL SYSTEM");
        title.setFont(Theme.H2);
        title.setForeground(Color.WHITE);
        topBar.add(title, BorderLayout.WEST);

        JPanel rightSide = new JPanel(new BorderLayout(10, 0));
        rightSide.setBackground(Theme.TOPBAR);
        JLabel userLabel = new JLabel(session.getDisplayName());
        userLabel.setFont(Theme.BASE);
        userLabel.setForeground(Color.WHITE);
        rightSide.add(userLabel, BorderLayout.WEST);
        JButton logout = new JButton("Logout");
        Theme.styleActionButton(logout, Theme.DANGER);
        logout.addActionListener(e -> logout());
        rightSide.add(logout, BorderLayout.EAST);
        topBar.add(rightSide, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout());
        root.add(topBar, BorderLayout.NORTH);
        root.add(sidebar, BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);
        setContentPane(root);
    }

    /** Registers a page and its sidebar button; the first page becomes visible. */
    protected void addPage(String label, JPanel panel) {
        pages.add(new NavPage(label, panel));
        center.add(panel, label);
        JButton button = new JButton(label);
        Theme.styleNavButton(button);
        button.addActionListener(e -> showPage(label));
        navButtons.add(button);
        sidebar.add(button);
        if (pages.size() == 1) {
            showPage(label);
        }
    }

    protected void showPage(String label) {
        cards.show(center, label);
        for (int i = 0; i < navButtons.size(); i++) {
            boolean active = pages.get(i).label.equals(label);
            navButtons.get(i).setBackground(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR);
        }
        for (NavPage page : pages) {
            if (page.label.equals(label) && page.panel instanceof Refreshable) {
                ((Refreshable) page.panel).refresh();
            }
        }
    }

    /** Logout returns to the login window; repositories already saved on disk. */
    protected void logout() {
        setVisible(false);
        dispose();
        try {
            new LoginFrame(context).setVisible(true);
        } catch (RuntimeException problem) {
            System.out.println("Could not reopen the login window: " + problem.getMessage());
        }
    }

    /** Panels implement this to reload fresh data whenever their page opens. */
    public interface Refreshable {
        void refresh();
    }
}
