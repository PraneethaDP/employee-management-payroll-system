package ems.ui;

import ems.util.EMSException;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Shared helpers for every screen: message dialogs and safe parsing of the
 * raw text that users typed into Swing fields. All parsing failures become
 * EMSException with a beginner-friendly message, so panels never write their
 * own try/catch ladders.
 */
public final class UiUtil {

    private UiUtil() {
        // Static helpers only.
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showInfo(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    /** Shows the exception message; used for every EMSException in actions. */
    public static void showProblem(Component parent, EMSException e) {
        showError(parent, e.getMessage());
    }

    public static int parseInt(String text, String fieldName) throws EMSException {
        String value = text == null ? "" : text.trim();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new EMSException(fieldName + " must be a whole number (got '" + value + "').");
        }
    }

    public static double parseMoney(String text, String fieldName) throws EMSException {
        String value = text == null ? "" : text.trim();
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new EMSException(fieldName + " must be a number like 50000 (got '" + value + "').");
        }
    }

    /** Dates are typed as yyyy-MM-dd, e.g. 2026-12-11. */
    public static LocalDate parseDate(String text, String fieldName) throws EMSException {
        String value = text == null ? "" : text.trim();
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new EMSException(fieldName + " must use the format yyyy-MM-dd, e.g. 2026-12-11.");
        }
    }
}
