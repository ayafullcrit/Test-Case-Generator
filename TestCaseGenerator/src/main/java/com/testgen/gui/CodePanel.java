package com.testgen.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.testgen.config.AppConfig;
import com.testgen.model.ExecutionResult;
import com.testgen.model.ExecutionResult.Verdict;
import com.testgen.model.TestCase;
import com.testgen.service.AIService;
import com.testgen.service.CodeRunnerService;
import com.testgen.service.DatabaseService;

/**
 * Tab 3: Sinh code (AC/WA/TLE), biên dịch, chạy và so sánh kết quả.
 */
public class CodePanel extends JPanel {

    private final JTextArea txtCode;
    private final DefaultTableModel resultTableModel;
    private final JTable resultTable;
    private final JLabel lblStatus, lblSummary;
    private final JButton btnGenAC, btnGenWA, btnGenTLE, btnRun;

    private final AIService         aiService    = new AIService();
    private final CodeRunnerService codeRunner   = new CodeRunnerService();
    private final DatabaseService   dbService    = new DatabaseService();

    // Tham chiếu đến TestCasePanel để lấy test cases & cập nhật expected output
    private TestCasePanel testCasePanel;

    public CodePanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(UIStyle.LIGHT_BG);

        // ── Toolbar ───────────────────────────────
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        UIStyle.styleToolbar(toolbar);
        
        btnGenAC  = UIStyle.createSuccessButton("Sinh Code AC");
        btnGenWA  = UIStyle.createDangerButton("Sinh Code WA");
        btnGenTLE = UIStyle.createWarningButton("Sinh Code TLE");
        btnRun    = UIStyle.createPrimaryButton("Biên dịch & Chạy");
        UIStyle.setButtonIcon(btnGenAC, "OptionPane.informationIcon");
        UIStyle.setButtonIcon(btnGenWA, "OptionPane.errorIcon");
        UIStyle.setButtonIcon(btnGenTLE, "OptionPane.warningIcon");
        UIStyle.setButtonIcon(btnRun, "FileView.computerIcon");

        toolbar.add(btnGenAC);
        toolbar.add(btnGenWA);
        toolbar.add(btnGenTLE);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(btnRun);

        // ── Split: code bên trái, kết quả bên phải ──
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.55);

        // Bên trái: code editor
        JPanel codePanel = new JPanel(new BorderLayout());
        codePanel.setBackground(UIStyle.PANEL_BG);
        codePanel.setBorder(UIStyle.createSectionBorder("Code C++"));
        txtCode = new JTextArea();
        txtCode.setFont(UIStyle.MONO_FONT);
        txtCode.setTabSize(4);
        txtCode.setBackground(UIStyle.SURFACE_BG);
        txtCode.setForeground(UIStyle.DARK_TEXT);
        codePanel.add(new JScrollPane(txtCode), BorderLayout.CENTER);

        // Bên phải: bảng kết quả
        JPanel resultPanel = new JPanel(new BorderLayout());
        resultPanel.setBackground(UIStyle.PANEL_BG);
        resultPanel.setBorder(UIStyle.createSectionBorder("Kết quả chạy"));

        String[] cols = {"#", "Verdict", "Time (ms)"};
        resultTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        resultTable = new JTable(resultTableModel);
        resultTable.getColumnModel().getColumn(0).setMaxWidth(40);
        resultTable.getColumnModel().getColumn(1).setMaxWidth(80);
        resultTable.getColumnModel().getColumn(2).setMaxWidth(100);
        resultTable.setBackground(UIStyle.SURFACE_BG);
        resultTable.setForeground(UIStyle.DARK_TEXT);
        resultTable.setFont(UIStyle.NORMAL_FONT);
        resultTable.setRowHeight(24);

        // Tô màu cột Verdict
        resultTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                if (!sel && v != null) {
                    String s = v.toString();
                    switch (s) {
                        case "AC":  c.setForeground(UIStyle.STATUS_SUCCESS); break;
                        case "WA":  c.setForeground(UIStyle.STATUS_ERROR); break;
                        case "TLE": c.setForeground(UIStyle.ACCENT_ORANGE); break;
                        case "CE": case "RE": c.setForeground(UIStyle.ACCENT_PURPLE); break;
                        default:    c.setForeground(Color.GRAY); break;
                    }
                    c.setFont(c.getFont().deriveFont(Font.BOLD));
                }
                return c;
            }
        });

        lblSummary = new JLabel(" ");
        lblSummary.setFont(UIStyle.BUTTON_FONT);
        lblSummary.setForeground(UIStyle.SUBTLE_TEXT);
        lblSummary.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        resultPanel.add(new JScrollPane(resultTable), BorderLayout.CENTER);
        resultPanel.add(lblSummary, BorderLayout.SOUTH);

        split.setLeftComponent(codePanel);
        split.setRightComponent(resultPanel);

        // ── Status ────────────────────────────────
        lblStatus = new JLabel("Sẵn sàng.");
        lblStatus.setFont(UIStyle.NORMAL_FONT);
        lblStatus.setForeground(UIStyle.DARK_TEXT);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));

        add(toolbar,  BorderLayout.NORTH);
        add(split,    BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        // ── Sự kiện ──────────────────────────────
        btnGenAC.addActionListener(e -> generateCode("AC"));
        btnGenWA.addActionListener(e -> generateCode("WA"));
        btnGenTLE.addActionListener(e -> generateCode("TLE"));
        btnRun.addActionListener(e -> compileAndRun());
    }

    public void setTestCasePanel(TestCasePanel p) { this.testCasePanel = p; }

    // ── Sinh code bằng AI ───────────────────────────────────────

    private void generateCode(String type) {
        if (testCasePanel == null || testCasePanel.getCurrentProblem() == null) {
            JOptionPane.showMessageDialog(this, "Chưa có đề bài. Vui lòng nhập đề ở Tab 1.");
            return;
        }

        setStatus("Đang sinh code " + type + "...");
        setButtonsEnabled(false);

        String problemText = testCasePanel.getCurrentProblem().getDescription();
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return aiService.generateCode(problemText, type);
            }
            @Override
            protected void done() {
                try {
                    txtCode.setText(get());
                    setStatus("Đã sinh code " + type + ".");
                } catch (Exception ex) {
                    setStatus("Lỗi sinh code: " + ex.getCause().getMessage());
                    JOptionPane.showMessageDialog(CodePanel.this,
                        ex.getCause().getMessage(), "Lỗi AI", JOptionPane.ERROR_MESSAGE);
                }
                setButtonsEnabled(true);
            }
        }.execute();
    }

    // ── Biên dịch & Chạy trên tất cả test ──────────────────────

    private void compileAndRun() {
        String code = txtCode.getText().trim();
        if (code.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có code. Hãy sinh code hoặc nhập thủ công.");
            return;
        }
        if (testCasePanel == null || testCasePanel.getTestCases().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có test cases. Vui lòng sinh test ở Tab 1.");
            return;
        }

        List<TestCase> tests = testCasePanel.getTestCases();
        int timeLimit = AppConfig.getInstance().getTimeLimitMs();

        // Kiểm tra: nếu chưa có expected output, hỏi người dùng có muốn chạy AC trước
        boolean hasExpected = tests.stream().anyMatch(t ->
            t.getExpectedOutput() != null && !t.getExpectedOutput().isEmpty());

        if (!hasExpected) {
            int opt = JOptionPane.showConfirmDialog(this,
                "Chưa có Expected Output.\nChạy code này làm code chuẩn (AC) để tạo Expected Output?",
                "Tạo Expected Output", JOptionPane.YES_NO_OPTION);

            if (opt == JOptionPane.YES_OPTION) {
                runAsOracle(code, tests, timeLimit);
                return;
            }
            // Nếu No → vẫn chạy nhưng không so sánh được, tất cả sẽ là UNKNOWN
        }

        setStatus("Đang biên dịch & chạy " + tests.size() + " test...");
        setButtonsEnabled(false);

        new SwingWorker<List<ExecutionResult>, Void>() {
            @Override
            protected List<ExecutionResult> doInBackground() {
                return codeRunner.runAllTests(code, "user_code", tests, timeLimit);
            }
            @Override
            protected void done() {
                try {
                    List<ExecutionResult> results = get();
                    displayResults(results);
                    saveResultsToDB(code, results);
                } catch (Exception ex) {
                    setStatus("Lỗi: " + ex.getMessage());
                }
                setButtonsEnabled(true);
            }
        }.execute();
    }

    /** Chạy code làm Oracle: lấy output làm expected. */
    private void runAsOracle(String code, List<TestCase> tests, int timeLimit) {
        setStatus("Đang chạy code AC để tạo expected output...");
        setButtonsEnabled(false);

        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() {
                return codeRunner.generateExpectedOutputs(code, tests, timeLimit);
            }
            @Override
            protected void done() {
                try {
                    List<String> outputs = get();
                    if (outputs == null) {
                        setStatus("Lỗi biên dịch code AC.");
                        JOptionPane.showMessageDialog(CodePanel.this,
                            "Compile Error. Kiểm tra lại code.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                    } else {
                        testCasePanel.updateExpectedOutputs(outputs);
                        long ok = outputs.stream().filter(o -> o != null).count();
                        setStatus("Đã tạo expected output cho " + ok + "/" + outputs.size() + " test.");
                    }
                } catch (Exception ex) {
                    setStatus("Lỗi: " + ex.getMessage());
                }
                setButtonsEnabled(true);
            }
        }.execute();
    }

    // ── Hiển thị kết quả ────────────────────────────────────────

    private void displayResults(List<ExecutionResult> results) {
        resultTableModel.setRowCount(0);
        int acCount = 0;
        for (int i = 0; i < results.size(); i++) {
            ExecutionResult er = results.get(i);
            resultTableModel.addRow(new Object[] {
                i + 1,
                er.getVerdict().name(),
                er.getVerdict() == Verdict.TLE ? ">" + AppConfig.getInstance().getTimeLimitMs() : er.getTimeMs()
            });
            if (er.getVerdict() == Verdict.AC) acCount++;
        }

        String summary = String.format("Kết quả: %d/%d AC", acCount, results.size());
        lblSummary.setText(summary);
        lblSummary.setForeground(acCount == results.size() ? new Color(0, 150, 0) : new Color(200, 0, 0));
        setStatus("Hoàn tất. " + summary);
    }

    /** Lưu kết quả vào DB. */
    private void saveResultsToDB(String code, List<ExecutionResult> results) {
        if (testCasePanel == null || testCasePanel.getCurrentProblem() == null) return;
        try {
            // Xác định code type dựa trên kết quả
            long acCount = results.stream().filter(r -> r.getVerdict() == Verdict.AC).count();
            String codeType = (acCount == results.size()) ? "AC" : "TESTED";

            // Tạo JSON chi tiết
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) json.append(",");
                ExecutionResult r = results.get(i);
                json.append(String.format("{\"test\":%d,\"verdict\":\"%s\",\"timeMs\":%d}",
                    i + 1, r.getVerdict().name(), r.getTimeMs()));
            }
            json.append("]");

            dbService.saveExecutionResult(
                testCasePanel.getCurrentProblem().getId(),
                codeType, code,
                (int) acCount, results.size(),
                json.toString()
            );
        } catch (Exception ignored) {}
    }

    // ── Helpers ──────────────────────────────────────────────────

    private void setStatus(String msg) { lblStatus.setText(msg); }

    private void setButtonsEnabled(boolean enabled) {
        btnGenAC.setEnabled(enabled);
        btnGenWA.setEnabled(enabled);
        btnGenTLE.setEnabled(enabled);
        btnRun.setEnabled(enabled);
    }
}

