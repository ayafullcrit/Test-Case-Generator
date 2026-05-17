package com.testgen.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.io.File;
import java.nio.file.Files;
import java.util.Base64;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;

import com.testgen.model.Problem;
import com.testgen.model.TestCase;
import com.testgen.service.AIService;
import com.testgen.service.DatabaseService;

/**
 * Tab 1: Nhập đề bài (text hoặc ảnh) và phân tích bằng AI.
 */
public class ProblemPanel extends JPanel {

    private final JTextArea txtProblem; // Nội dung đề
    private final JTextArea txtAnalysis; // Kết quả phân tích
    private final JSpinner spnTestCount; // Số test cần sinh
    private final JButton btnAnalyze, btnGenTests, btnLoadImage, btnSave;
    private final JLabel lblStatus;

    private final AIService aiService = new AIService();
    private final DatabaseService dbService = new DatabaseService();

    // Đề bài hiện tại (sau khi lưu sẽ có ID)
    private Problem currentProblem;

    // Callback khi đề đã được lưu + test sinh xong → thông báo cho các tab khác
    private Runnable onProblemSaved;
    private java.util.function.BiConsumer<Problem, List<TestCase>> onTestsGenerated;

    public ProblemPanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(UIStyle.LIGHT_BG);

        // ── Toolbar ───────────────────────────────
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        UIStyle.styleToolbar(toolbar);
        
        btnLoadImage = UIStyle.createPrimaryButton("Tải Ảnh");
        btnAnalyze = UIStyle.createSpecialButton("Phân Tích Đề");
        btnSave = UIStyle.createSuccessButton("Lưu Đề");
        btnGenTests = UIStyle.createPrimaryButton("Sinh Test Case");
        UIStyle.setButtonIcon(btnLoadImage, "FileView.directoryIcon");
        UIStyle.setButtonIcon(btnAnalyze, "FileView.fileIcon");
        UIStyle.setButtonIcon(btnSave, "FileView.floppyDriveIcon");
        UIStyle.setButtonIcon(btnGenTests, "Tree.closedIcon");

        toolbar.add(btnLoadImage);
        toolbar.add(btnAnalyze);
        toolbar.add(btnSave);
        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.add(new JLabel("Số test:"));
        spnTestCount = new JSpinner(new SpinnerNumberModel(10, 1, 100, 1));
        spnTestCount.setFont(UIStyle.NORMAL_FONT);
        toolbar.add(spnTestCount);
        toolbar.add(btnGenTests);

        // ── Nội dung chính (split trái/phải) ──────
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.5);

        // Bên trái: nhập đề
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(UIStyle.PANEL_BG);
        leftPanel.setBorder(UIStyle.createSectionBorder("Nội dung đề bài"));
        txtProblem = new JTextArea();
        txtProblem.setLineWrap(true);
        txtProblem.setWrapStyleWord(true);
        txtProblem.setFont(UIStyle.MONO_FONT);
        txtProblem.setBackground(UIStyle.SURFACE_BG);
        txtProblem.setForeground(UIStyle.DARK_TEXT);
        leftPanel.add(new JScrollPane(txtProblem), BorderLayout.CENTER);

        // Bên phải: kết quả phân tích
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(UIStyle.PANEL_BG);
        rightPanel.setBorder(BorderFactory.createTitledBorder("Kết quả phân tích (AI)"));
        txtAnalysis = new JTextArea();
        txtAnalysis.setLineWrap(true);
        txtAnalysis.setWrapStyleWord(true);
        txtAnalysis.setEditable(false);
        txtAnalysis.setFont(UIStyle.MONO_FONT);
        txtAnalysis.setBackground(UIStyle.SURFACE_BG);
        txtAnalysis.setForeground(UIStyle.DARK_TEXT);
        rightPanel.add(new JScrollPane(txtAnalysis), BorderLayout.CENTER);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);

        // ── Status bar ────────────────────────────
        lblStatus = new JLabel("Sẵn sàng.");
        lblStatus.setFont(UIStyle.NORMAL_FONT);
        lblStatus.setForeground(UIStyle.DARK_TEXT);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));

        add(toolbar, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        // ── Sự kiện ──────────────────────────────
        btnLoadImage.addActionListener(e -> loadImage());
        btnAnalyze.addActionListener(e -> analyzeProblem());
        btnSave.addActionListener(e -> saveProblem());
        btnGenTests.addActionListener(e -> generateTests());
    }

    // ── Callback setters ────────────────────────────────────────

    public void setOnProblemSaved(Runnable r) {
        this.onProblemSaved = r;
    }

    public void setOnTestsGenerated(java.util.function.BiConsumer<Problem, List<TestCase>> c) {
        this.onTestsGenerated = c;
    }

    public Problem getCurrentProblem() {
        return currentProblem;
    }

    // ── Tải ảnh đề bài → OCR qua AI ────────────────────────────

    private void loadImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Hình ảnh (PNG, JPG)", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;

        File file = fc.getSelectedFile();
        setStatus("Đang trích xuất text từ ảnh...");
        setButtonsEnabled(false);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                byte[] bytes = Files.readAllBytes(file.toPath());
                String base64 = Base64.getEncoder().encodeToString(bytes);
                String mime = file.getName().toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
                return aiService.extractTextFromImage(base64, mime);
            }

            @Override
            protected void done() {
                try {
                    txtProblem.setText(get());
                    setStatus("Đã trích xuất text từ ảnh.");
                } catch (Exception ex) {
                    setStatus("Lỗi OCR: " + ex.getCause().getMessage());
                    JOptionPane.showMessageDialog(ProblemPanel.this,
                            ex.getCause().getMessage(), "Lỗi OCR", JOptionPane.ERROR_MESSAGE);
                }
                setButtonsEnabled(true);
            }
        }.execute();
    }

    // ── Phân tích đề bằng AI ────────────────────────────────────

    private void analyzeProblem() {
        String text = txtProblem.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập nội dung đề bài trước.");
            return;
        }

        setStatus("Đang phân tích đề...");
        setButtonsEnabled(false);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return aiService.analyzeProblem(text);
            }

            @Override
            protected void done() {
                try {
                    String json = get();
                    txtAnalysis.setText(json);
                    setStatus("Phân tích hoàn tất.");
                } catch (Exception ex) {
                    setStatus("Lỗi phân tích: " + ex.getCause().getMessage());
                    JOptionPane.showMessageDialog(ProblemPanel.this,
                            ex.getCause().getMessage(), "Lỗi AI", JOptionPane.ERROR_MESSAGE);
                }
                setButtonsEnabled(true);
            }
        }.execute();
    }

    // ── Lưu đề vào DB ──────────────────────────────────────────

    private void saveProblem() {
        String text = txtProblem.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có nội dung đề bài.");
            return;
        }

        String title = JOptionPane.showInputDialog(this, "Nhập tiêu đề đề bài:", "Lưu đề", JOptionPane.PLAIN_MESSAGE);
        if (title == null || title.isBlank())
            return;

        try {
            Problem p = new Problem(title.trim(), text);
            p.setAnalysisJson(txtAnalysis.getText().trim());
            dbService.saveProblem(p);
            currentProblem = p;
            setStatus("Đã lưu: [" + p.getId() + "] " + p.getTitle());
            if (onProblemSaved != null)
                onProblemSaved.run();

        } catch (Exception ex) {
            ex.printStackTrace();

            // Hiện thêm cause nếu có
            String detail = ex.getMessage();
            if (ex.getCause() != null)
                detail += "\nCause: " + ex.getCause().getMessage();

            JOptionPane.showMessageDialog(this, "Lỗi lưu DB: " + detail,
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Sinh test cases ─────────────────────────────────────────

    private void generateTests() {
        String text = txtProblem.getText().trim();
        String analysis = txtAnalysis.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có nội dung đề bài.");
            return;
        }
        if (currentProblem == null || currentProblem.getId() <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng Lưu Đề trước khi sinh test.");
            return;
        }

        int count = (int) spnTestCount.getValue();
        setStatus("Đang sinh " + count + " test cases...");
        setButtonsEnabled(false);

        new SwingWorker<List<TestCase>, Void>() {
            @Override
            protected List<TestCase> doInBackground() throws Exception {
                List<TestCase> tests = aiService.generateTestCases(text, analysis, count);
                // Lưu vào DB
                dbService.saveTestCases(tests, currentProblem.getId());
                return tests;
            }

            @Override
            protected void done() {
                try {
                    List<TestCase> tests = get();
                    setStatus("Đã sinh " + tests.size() + " test cases.");
                    if (onTestsGenerated != null) {
                        onTestsGenerated.accept(currentProblem, tests);
                    }
                } catch (Exception ex) {
                    setStatus("Lỗi sinh test: " + ex.getCause().getMessage());
                    JOptionPane.showMessageDialog(ProblemPanel.this,
                            ex.getCause().getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
                setButtonsEnabled(true);
            }
        }.execute();
    }

    // ── Helpers ──────────────────────────────────────────────────

    private void setStatus(String msg) {
        lblStatus.setText(msg);
    }

    private void setButtonsEnabled(boolean enabled) {
        btnAnalyze.setEnabled(enabled);
        btnGenTests.setEnabled(enabled);
        btnLoadImage.setEnabled(enabled);
        btnSave.setEnabled(enabled);
    }

    /** Cho phép load đề bài từ bên ngoài (khi chọn từ danh sách). */
    public void loadProblem(Problem p) {
        currentProblem = p;
        txtProblem.setText(p.getDescription());
        txtAnalysis.setText(p.getAnalysisJson() != null ? p.getAnalysisJson() : "");
        setStatus("Đã tải đề: " + p.getTitle());
    }
}


