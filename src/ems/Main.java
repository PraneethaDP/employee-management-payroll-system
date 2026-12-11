package ems;

import ems.ui.AppContext;
import ems.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point (Phase 7).
 *
 * Boot order follows the persistence design of Phase 4: create/verify the data
 * files, load every repository, build the wired services exactly once, and only
 * then open the login window. The GUI is started with
 * SwingUtilities.invokeLater so all Swing work runs on the Event Dispatch
 * Thread, while file loading happens here on the startup thread before any
 * window exists.
 */
public final class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to the cross-platform look and feel automatically.
        }

        final AppContext context;
        try {
            context = AppContext.production();
        } catch (ems.util.EMSException startupProblem) {
            System.err.println("Startup failed: " + startupProblem.getMessage());
            javax.swing.JOptionPane.showMessageDialog(null,
                    startupProblem.getMessage(), "Startup failed",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }
        System.out.println(context.startupSummary());

        SwingUtilities.invokeLater(() -> new LoginFrame(context).setVisible(true));
    }
}
