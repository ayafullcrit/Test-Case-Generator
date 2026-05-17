package com.testgen.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.testgen.model.Problem;
import com.testgen.model.TestCase;
import com.testgen.service.DatabaseService;

/**
 * Tab 2: Hien thi va quan ly danh sach test cases.
 */
public class TestCasePanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextArea txtInput;
    private final JTextArea txtOutput;
    private final JLabel lblStatus;

    private final DatabaseService dbService = new DatabaseService();
    private Problem currentProblem;
    private List<TestCase> testCases = new ArrayList<>();

    public TestCasePanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(UIStyle.LIGHT_BG);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        UIStyle.styleToolbar(toolbar);

        JButton btnRefresh = UIStyle.createPrimaryButton("Tai lai");
        JButton btnDelete = UIStyle.createDangerButton("Xoa tat ca");
        UIStyle.setButtonIcon(btnRefresh, "FileChooser.upFolderIcon");
        UIStyle.setButtonIcon(btnDelete, "OptionPane.errorIcon");
        toolbar.add(btnRefresh);
        toolbar.add(btnDelete);

        String[] cols = {"#", "Loai", "Input (preview)", "Co Output?"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.getColumnModel().getColumn(1).setMaxWidth(80);
        table.getColumnModel().getColumn(3).setMaxWidth(90);
        table.setBackground(UIStyle.SURFACE_BG);
        table.setForeground(UIStyle.DARK_TEXT);
        table.setFont(UIStyle.NORMAL_FONT);
        table.setRowHeight(24);

        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                if (!sel && v != null) {
                    String value = v.toString();
                    c.setForeground("Co".equals(value) ? UIStyle.STATUS_SUCCESS : UIStyle.STATUS_ERROR);
                    c.setFont(c.getFont().deriveFont(Font.BOLD));
                }
                return c;
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(0, 200));

        JPanel detailPanel = new JPanel(new GridLayout(1, 2, 5, 0));
        detailPanel.setBackground(UIStyle.PANEL_BG);
        detailPanel.setBorder(UIStyle.createSectionBorder("Chi tiet Test Case"));

        JPanel inPanel = new JPanel(new BorderLayout());
        inPanel.setBackground(UIStyle.PANEL_BG);
        inPanel.setBorder(UIStyle.createSectionBorder("Input"));
        txtInput = new JTextArea();
        txtInput.setEditable(false);
        txtInput.setFont(UIStyle.MONO_FONT);
        txtInput.setBackground(UIStyle.SURFACE_BG);
        txtInput.setForeground(UIStyle.DARK_TEXT);
        inPanel.add(new JScrollPane(txtInput));

        JPanel outPanel = new JPanel(new BorderLayout());
        outPanel.setBackground(UIStyle.PANEL_BG);
        outPanel.setBorder(UIStyle.createSectionBorder("Expected Output"));
        txtOutput = new JTextArea();
        txtOutput.setEditable(false);
        txtOutput.setFont(UIStyle.MONO_FONT);
        txtOutput.setBackground(UIStyle.SURFACE_BG);
        txtOutput.setForeground(UIStyle.DARK_TEXT);
        outPanel.add(new JScrollPane(txtOutput));

        detailPanel.add(inPanel);
        detailPanel.add(outPanel);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, detailPanel);
        split.setResizeWeight(0.45);

        lblStatus = new JLabel("Chua chon de bai.");
        lblStatus.setFont(UIStyle.NORMAL_FONT);
        lblStatus.setForeground(UIStyle.DARK_TEXT);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedTest();
            }
        });
        btnRefresh.addActionListener(e -> refreshTests());
        btnDelete.addActionListener(e -> deleteAllTests());
    }

    public void loadTests(Problem problem, List<TestCase> tests) {
        this.currentProblem = problem;
        this.testCases = tests;
        refreshTable();
        lblStatus.setText("De: " + problem.getTitle() + " - " + tests.size() + " test cases");
    }

    public List<TestCase> getTestCases() {
        return testCases;
    }

    public Problem getCurrentProblem() {
        return currentProblem;
    }

    private void refreshTests() {
        if (currentProblem == null) {
            return;
        }
        try {
            testCases = dbService.getTestCasesByProblem(currentProblem.getId());
            refreshTable();
            lblStatus.setText("Da tai " + testCases.size() + " test cases tu DB.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Loi: " + ex.getMessage());
        }
    }

    private void deleteAllTests() {
        if (currentProblem == null) {
            return;
        }
        int opt = JOptionPane.showConfirmDialog(this,
                "Xoa tat ca test cases cua de nay?", "Xac nhan", JOptionPane.YES_NO_OPTION);
        if (opt != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            dbService.deleteTestCasesByProblem(currentProblem.getId());
            testCases.clear();
            refreshTable();
            lblStatus.setText("Da xoa tat ca test cases.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Loi: " + ex.getMessage());
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (int i = 0; i < testCases.size(); i++) {
            TestCase tc = testCases.get(i);
            tableModel.addRow(new Object[] {
                    i + 1,
                    tc.getType() != null ? tc.getType().name() : "?",
                    tc.getInputPreview(),
                    (tc.getExpectedOutput() != null && !tc.getExpectedOutput().isEmpty()) ? "Co" : "Khong"
            });
        }
        txtInput.setText("");
        txtOutput.setText("");
    }

    private void showSelectedTest() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= testCases.size()) {
            return;
        }
        TestCase tc = testCases.get(row);
        txtInput.setText(tc.getInput());
        txtOutput.setText(tc.getExpectedOutput() != null ? tc.getExpectedOutput() : "(Chua co)");
    }

    public void updateExpectedOutputs(List<String> outputs) {
        for (int i = 0; i < testCases.size() && i < outputs.size(); i++) {
            if (outputs.get(i) != null) {
                testCases.get(i).setExpectedOutput(outputs.get(i));
                try {
                    dbService.updateTestCaseOutput(testCases.get(i).getId(), outputs.get(i));
                } catch (Exception ignored) {
                }
            }
        }
        refreshTable();
    }
}
