package ems.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Font;

/**
 * One place for the visual language of the application (colors, fonts, button
 * and card styling). Every screen calls these helpers, so the whole GUI keeps
 * the same look without each file repeating styling code.
 */
public final class Theme {

    public static final Color SIDEBAR = new Color(32, 44, 67);
    public static final Color SIDEBAR_ACTIVE = new Color(41, 128, 185);
    public static final Color TOPBAR = new Color(41, 128, 185);
    public static final Color BACKGROUND = new Color(245, 247, 250);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(44, 62, 80);
    public static final Color MUTED = new Color(120, 130, 145);
    public static final Color ACCENT = new Color(41, 128, 185);
    public static final Color SUCCESS = new Color(39, 174, 96);
    public static final Color DANGER = new Color(192, 57, 43);
    public static final Color TABLE_GRID = new Color(220, 225, 232);

    public static final Font BASE = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font H2 = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font H1 = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font BIG_NUMBER = new Font("Segoe UI", Font.BOLD, 30);

    private Theme() {
        // Constants and styling helpers only.
    }

    /** Primary button: accent background, white text, generous padding. */
    public static void stylePrimaryButton(JButton button) {
        button.setFont(H2);
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(8, 18, 8, 18));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Smaller form button with an explicit color (SUCCESS or DANGER). */
    public static void styleActionButton(JButton button, Color color) {
        button.setFont(BASE);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(6, 14, 6, 14));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Sidebar button: flat dark button that highlights when selected. */
    public static void styleNavButton(JButton button) {
        button.setFont(H2);
        button.setBackground(SIDEBAR);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setBorder(new EmptyBorder(12, 18, 12, 18));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** White card with a soft border and padding, used by dashboards/forms. */
    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD);
        panel.setBorder(new CompoundBorder(
                new LineBorder(TABLE_GRID, 1, true),
                new EmptyBorder(14, 16, 14, 16)));
        return panel;
    }

    public static void applyTo(JPanel panel) {
        panel.setBackground(BACKGROUND);
        panel.setFont(BASE);
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(H1);
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL);
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BASE);
        label.setForeground(TEXT);
        return label;
    }
}
