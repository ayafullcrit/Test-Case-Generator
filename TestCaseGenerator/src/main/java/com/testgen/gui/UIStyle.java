package com.testgen.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

/**
 * Quan ly kieu dang va mau sac cho giao dien.
 */
public final class UIStyle {

    private UIStyle() {
    }

    static {
        System.setProperty("swing.aatext", "true");
        System.setProperty("awt.useSystemAAFontSettings", "on");
        UIManager.put("swing.boldMetal", false);
    }

    public static final Color PRIMARY_BLUE = new Color(16, 104, 198);
    public static final Color PRIMARY_DARK = new Color(8, 70, 140);
    public static final Color ACCENT_GREEN = new Color(19, 166, 96);
    public static final Color ACCENT_RED = new Color(220, 60, 58);
    public static final Color ACCENT_ORANGE = new Color(232, 136, 35);
    public static final Color ACCENT_PURPLE = new Color(136, 72, 201);

    public static final Color LIGHT_BG = new Color(230, 238, 248);
    public static final Color PANEL_BG = new Color(242, 248, 255);
    public static final Color SURFACE_BG = new Color(255, 255, 255);
    public static final Color BORDER_SOFT = new Color(158, 183, 210);
    public static final Color DARK_TEXT = new Color(28, 39, 51);
    public static final Color SUBTLE_TEXT = new Color(78, 95, 113);
    public static final Color LIGHT_TEXT = Color.WHITE;

    public static final Color STATUS_SUCCESS = new Color(39, 174, 96);
    public static final Color STATUS_WARNING = new Color(241, 196, 15);
    public static final Color STATUS_ERROR = new Color(192, 57, 43);

    public static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font BUTTON_FONT = new Font("Segoe UI Semibold", Font.BOLD, 13);
    public static final Font NORMAL_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font MONO_FONT = new Font("Consolas", Font.PLAIN, 13);

    public static JButton createStyledButton(String text, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setFont(BUTTON_FONT);
        btn.setBackground(bgColor);
        btn.setForeground(LIGHT_TEXT);
        btn.setMargin(new Insets(9, 16, 9, 16));
        btn.setBorder(new CompoundBorder(
                BorderFactory.createLineBorder(darkenColor(bgColor), 2),
                new EmptyBorder(6, 14, 6, 14)));
        btn.setUI(new BasicButtonUI());
        btn.setFocusPainted(false);
        btn.setBorderPainted(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setContentAreaFilled(true);
        btn.setOpaque(true);

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(brightenColor(bgColor));
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(bgColor);
            }
        });

        return btn;
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY_BLUE);
    }

    public static JButton createSuccessButton(String text) {
        return createStyledButton(text, ACCENT_GREEN);
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, ACCENT_RED);
    }

    public static JButton createWarningButton(String text) {
        return createStyledButton(text, ACCENT_ORANGE);
    }

    public static JButton createSpecialButton(String text) {
        return createStyledButton(text, ACCENT_PURPLE);
    }

    public static void setButtonIcon(JButton button, String uiManagerKey) {
        Icon icon = UIManager.getIcon(uiManagerKey);
        if (icon != null) {
            button.setIcon(icon);
            button.setIconTextGap(8);
            button.setHorizontalTextPosition(JButton.RIGHT);
        }
    }

    private static Color brightenColor(Color c) {
        int r = Math.min(255, c.getRed() + 28);
        int g = Math.min(255, c.getGreen() + 28);
        int b = Math.min(255, c.getBlue() + 28);
        return new Color(r, g, b);
    }

    private static Color darkenColor(Color c) {
        int r = Math.max(0, c.getRed() - 26);
        int g = Math.max(0, c.getGreen() - 26);
        int b = Math.max(0, c.getBlue() - 26);
        return new Color(r, g, b);
    }

    public static JPanel createStyledPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(PANEL_BG);
        panel.setBorder(BorderFactory.createLineBorder(BORDER_SOFT, 1));
        return panel;
    }

    public static JLabel createTitleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE_FONT);
        label.setForeground(DARK_TEXT);
        return label;
    }

    public static JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(NORMAL_FONT);
        label.setForeground(DARK_TEXT);
        return label;
    }

    public static Border createSectionBorder(String title) {
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER_SOFT, 1),
                title);
        border.setTitleFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        border.setTitleColor(SUBTLE_TEXT);
        return border;
    }

    public static void styleToolbar(JPanel toolbar) {
        toolbar.setBackground(PANEL_BG);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SOFT, 1),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
    }

    public static JPanel createHeaderPanel(String title) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY_BLUE);
        header.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(LIGHT_TEXT);

        header.add(titleLabel, BorderLayout.WEST);
        return header;
    }
}
