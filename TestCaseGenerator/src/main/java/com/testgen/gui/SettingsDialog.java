package com.testgen.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import com.testgen.config.AppConfig;
import com.testgen.service.DatabaseService;

/**
 * Dialog cài đặt: API Key, Database, Compiler.
 */
public class SettingsDialog extends JDialog {

    private final JTextField txtGeminiApiKey, txtGeminiModel;
    private final JComboBox<String> cmbGeminiProvider;
    private final JTextField txtGroqApiKey, txtGroqModel;
    private final JComboBox<String> cmbGroqProvider;
    private final JTextField txtDbServer, txtDbPort, txtDbName, txtDbUser;
    private final JPasswordField txtDbPassword;
    private final JCheckBox chkWindowsAuth;
    private final JTextField txtGppPath;
    private final JSpinner spnTimeLimit;

    public SettingsDialog(JFrame parent) {
        super(parent, "Cài Đặt Hệ Thống", true);
        setSize(520, 520);
        setLocationRelativeTo(parent);
        setResizable(false);
        getContentPane().setBackground(UIStyle.LIGHT_BG);

        AppConfig cfg = AppConfig.getInstance();

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UIStyle.BUTTON_FONT);
        tabs.setBackground(UIStyle.LIGHT_BG);
        tabs.setForeground(UIStyle.PRIMARY_DARK);
        JPanel aiPanel = new JPanel(new GridBagLayout());
        aiPanel.setBackground(UIStyle.LIGHT_BG);
        aiPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        // Gemini controls
        g.gridx = 0;
        g.gridy = 0;
        g.weightx = 0;
        JLabel lblGeminiApiKey = UIStyle.createLabel("Gemini API Key:");
        aiPanel.add(lblGeminiApiKey, g);
        g.gridx = 1;
        g.weightx = 1;
        txtGeminiApiKey = new JTextField(cfg.getGeminiApiKey(), 30);
        txtGeminiApiKey.setFont(UIStyle.NORMAL_FONT);
        txtGeminiApiKey.setBackground(Color.WHITE);
        aiPanel.add(txtGeminiApiKey, g);

        g.gridx = 0;
        g.gridy = 1;
        g.weightx = 0;
        JLabel lblGeminiModel = UIStyle.createLabel("Gemini Model:");
        aiPanel.add(lblGeminiModel, g);
        g.gridx = 1;
        g.weightx = 1;
        txtGeminiModel = new JTextField(cfg.getGeminiModel(), 30);
        txtGeminiModel.setFont(UIStyle.NORMAL_FONT);
        txtGeminiModel.setBackground(Color.WHITE);
        aiPanel.add(txtGeminiModel, g);

        g.gridx = 0;
        g.gridy = 2;
        g.weightx = 0;
        JLabel lblGeminiProvider = UIStyle.createLabel("Gemini Provider:");
        aiPanel.add(lblGeminiProvider, g);
        g.gridx = 1;
        g.weightx = 1;
        cmbGeminiProvider = new JComboBox<>(new String[] { "gemini", "groq" });
        cmbGeminiProvider.setSelectedItem(cfg.getGeminiProvider());
        cmbGeminiProvider.setFont(UIStyle.NORMAL_FONT);
        cmbGeminiProvider.setBackground(Color.WHITE);
        aiPanel.add(cmbGeminiProvider, g);

        cmbGeminiProvider.addActionListener(e -> {
            String p = (String) cmbGeminiProvider.getSelectedItem();
            if ("groq".equals(p)) {
                txtGeminiModel.setText("llama-3.3-70b-versatile");
            } else {
                txtGeminiModel.setText("gemini-2.0-flash");
            }
        });

        // Groq controls
        g.gridx = 0;
        g.gridy = 3;
        g.weightx = 0;
        JLabel lblGroqApiKey = UIStyle.createLabel("Groq API Key:");
        aiPanel.add(lblGroqApiKey, g);
        g.gridx = 1;
        g.weightx = 1;
        txtGroqApiKey = new JTextField(cfg.getGroqApiKey(), 30);
        txtGroqApiKey.setFont(UIStyle.NORMAL_FONT);
        txtGroqApiKey.setBackground(Color.WHITE);
        aiPanel.add(txtGroqApiKey, g);

        g.gridx = 0;
        g.gridy = 4;
        g.weightx = 0;
        JLabel lblGroqModel = UIStyle.createLabel("Groq Model:");
        aiPanel.add(lblGroqModel, g);
        g.gridx = 1;
        g.weightx = 1;
        txtGroqModel = new JTextField(cfg.getGroqModel(), 30);
        txtGroqModel.setFont(UIStyle.NORMAL_FONT);
        txtGroqModel.setBackground(Color.WHITE);
        aiPanel.add(txtGroqModel, g);

        g.gridx = 0;
        g.gridy = 5;
        g.weightx = 0;
        JLabel lblGroqProvider = UIStyle.createLabel("Groq Provider:");
        aiPanel.add(lblGroqProvider, g);
        g.gridx = 1;
        g.weightx = 1;
        cmbGroqProvider = new JComboBox<>(new String[] { "gemini", "groq" });
        cmbGroqProvider.setSelectedItem(cfg.getGroqProvider());
        cmbGroqProvider.setFont(UIStyle.NORMAL_FONT);
        cmbGroqProvider.setBackground(Color.WHITE);
        aiPanel.add(cmbGroqProvider, g);

        cmbGroqProvider.addActionListener(e -> {
            String p = (String) cmbGroqProvider.getSelectedItem();
            if ("groq".equals(p)) {
                txtGroqModel.setText("llama-3.3-70b-versatile");
            } else {
                txtGroqModel.setText("gemini-2.0-flash");
            }
        });

        g.gridx = 0;
        g.gridy = 6;
        g.gridwidth = 2;
        JLabel lblHint = new JLabel(
                "<html><small><i>Gemini (OCR & Phân tích) | Groq (Sinh Test & Code)</i></small></html>");
        lblHint.setFont(UIStyle.NORMAL_FONT);
        lblHint.setForeground(UIStyle.DARK_TEXT);
        aiPanel.add(lblHint, g);

        tabs.addTab("AI / API", aiPanel);

        // ── Tab Database ────────────────────────────
        JPanel dbPanel = new JPanel(new GridBagLayout());
        dbPanel.setBackground(UIStyle.LIGHT_BG);
        dbPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0;
        g.gridy = 0;
        g.weightx = 0;
        JLabel lblServer = UIStyle.createLabel("Server:");
        dbPanel.add(lblServer, g);
        g.gridx = 1;
        g.weightx = 1;
        txtDbServer = new JTextField(cfg.getDbServer(), 20);
        txtDbServer.setFont(UIStyle.NORMAL_FONT);
        txtDbServer.setBackground(Color.WHITE);
        dbPanel.add(txtDbServer, g);

        g.gridx = 0;
        g.gridy = 1;
        g.weightx = 0;
        JLabel lblPort = UIStyle.createLabel("Port:");
        dbPanel.add(lblPort, g);
        g.gridx = 1;
        g.weightx = 1;
        txtDbPort = new JTextField(cfg.getDbPort(), 20);
        txtDbPort.setFont(UIStyle.NORMAL_FONT);
        txtDbPort.setBackground(Color.WHITE);
        dbPanel.add(txtDbPort, g);

        g.gridx = 0;
        g.gridy = 2;
        g.weightx = 0;
        JLabel lblDbName = UIStyle.createLabel("Database:");
        dbPanel.add(lblDbName, g);
        g.gridx = 1;
        g.weightx = 1;
        txtDbName = new JTextField(cfg.getDbName(), 20);
        txtDbName.setFont(UIStyle.NORMAL_FONT);
        txtDbName.setBackground(Color.WHITE);
        dbPanel.add(txtDbName, g);

        g.gridx = 0;
        g.gridy = 3;
        g.weightx = 0;
        JLabel lblUser = UIStyle.createLabel("User:");
        dbPanel.add(lblUser, g);
        g.gridx = 1;
        g.weightx = 1;
        txtDbUser = new JTextField(cfg.getDbUser(), 20);
        txtDbUser.setFont(UIStyle.NORMAL_FONT);
        txtDbUser.setBackground(Color.WHITE);
        dbPanel.add(txtDbUser, g);

        g.gridx = 0;
        g.gridy = 4;
        g.weightx = 0;
        JLabel lblPwd = UIStyle.createLabel("Password:");
        dbPanel.add(lblPwd, g);
        g.gridx = 1;
        g.weightx = 1;
        txtDbPassword = new JPasswordField(cfg.getDbPassword(), 20);
        txtDbPassword.setFont(UIStyle.NORMAL_FONT);
        txtDbPassword.setBackground(Color.WHITE);
        dbPanel.add(txtDbPassword, g);

        g.gridx = 0;
        g.gridy = 5;
        g.gridwidth = 2;
        chkWindowsAuth = new JCheckBox("Dùng Windows Authentication", cfg.isDbWindowsAuth());
        chkWindowsAuth.setFont(UIStyle.NORMAL_FONT);
        chkWindowsAuth.setBackground(UIStyle.LIGHT_BG);
        dbPanel.add(chkWindowsAuth, g);

        g.gridx = 0;
        g.gridy = 6;
        g.gridwidth = 2;
        JButton btnTest = UIStyle.createPrimaryButton("Kiểm Tra Kết Nối");
        btnTest.addActionListener(e -> testDbConnection());
        dbPanel.add(btnTest, g);

        tabs.addTab("Database", dbPanel);

        // ── Tab Compiler ────────────────────────────
        JPanel compPanel = new JPanel(new GridBagLayout());
        compPanel.setBackground(UIStyle.LIGHT_BG);
        compPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0;
        g.gridy = 0;
        g.weightx = 0;
        g.gridwidth = 1;
        JLabel lblGppPath = UIStyle.createLabel("Đường dẫn g++:");
        compPanel.add(lblGppPath, g);
        g.gridx = 1;
        g.weightx = 1;
        txtGppPath = new JTextField(cfg.getGppPath(), 25);
        txtGppPath.setFont(UIStyle.NORMAL_FONT);
        txtGppPath.setBackground(Color.WHITE);
        compPanel.add(txtGppPath, g);

        g.gridx = 0;
        g.gridy = 1;
        g.weightx = 0;
        JLabel lblTimeLimit = UIStyle.createLabel("Time limit (ms):");
        compPanel.add(lblTimeLimit, g);
        g.gridx = 1;
        g.weightx = 1;
        spnTimeLimit = new JSpinner(new SpinnerNumberModel(cfg.getTimeLimitMs(), 500, 30000, 500));
        spnTimeLimit.setFont(UIStyle.NORMAL_FONT);
        compPanel.add(spnTimeLimit, g);

        tabs.addTab("Compiler", compPanel);
        tabs.setForegroundAt(0, UIStyle.PRIMARY_DARK);
        tabs.setForegroundAt(1, UIStyle.PRIMARY_DARK);
        tabs.setForegroundAt(2, UIStyle.PRIMARY_DARK);

        // ── Buttons ─────────────────────────────────
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setBackground(UIStyle.LIGHT_BG);
        JButton btnSave = UIStyle.createSuccessButton("Lưu");
        JButton btnCancel = UIStyle.createDangerButton("Hủy");

        btnSave.addActionListener(e -> {
            saveSettings();
            dispose();
        });
        btnCancel.addActionListener(e -> dispose());

        btnPanel.add(btnSave);
        btnPanel.add(btnCancel);

        // ── Layout ──────────────────────────────────
        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private void saveSettings() {
        AppConfig cfg = AppConfig.getInstance();
        cfg.setGeminiApiKey(txtGeminiApiKey.getText().trim());
        cfg.setGeminiModel(txtGeminiModel.getText().trim());
        cfg.setGeminiProvider((String) cmbGeminiProvider.getSelectedItem());
        cfg.setGroqApiKey(txtGroqApiKey.getText().trim());
        cfg.setGroqModel(txtGroqModel.getText().trim());
        cfg.setGroqProvider((String) cmbGroqProvider.getSelectedItem());
        cfg.setDbServer(txtDbServer.getText().trim());
        cfg.setDbPort(txtDbPort.getText().trim());
        cfg.setDbName(txtDbName.getText().trim());
        cfg.setDbUser(txtDbUser.getText().trim());
        cfg.setDbPassword(new String(txtDbPassword.getPassword()));
        cfg.setDbWindowsAuth(chkWindowsAuth.isSelected());
        cfg.setGppPath(txtGppPath.getText().trim());
        cfg.setTimeLimitMs((int) spnTimeLimit.getValue());
        cfg.save();
        JOptionPane.showMessageDialog(this, "Đã lưu cài đặt.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    private void testDbConnection() {
        // Lưu tạm cài đặt hiện tại trước khi test
        saveSettings();
        DatabaseService db = new DatabaseService();
        String msg = db.testConnectionMessage();
        int type = db.testConnection() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE;
        JOptionPane.showMessageDialog(this, msg, "Kiểm tra kết nối", type);
    }
}
