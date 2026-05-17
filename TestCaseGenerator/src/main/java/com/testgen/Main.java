package com.testgen;

import com.testgen.gui.MainFrame;
import javax.swing.*;

/**
 * Entry point của ứng dụng.
 */
public class Main {
    public static void main(String[] args) {
        // Sử dụng Look-and-Feel của hệ thống (Windows)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Khởi động GUI trên Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
