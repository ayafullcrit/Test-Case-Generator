package com.testgen.gui;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;

import com.testgen.model.Problem;
import com.testgen.service.DatabaseService;

/**
 * Cửa sổ chính: JTabbedPane 4 tab + menu bar.
 */
public class MainFrame extends JFrame {

    private final ProblemPanel problemPanel;
    private final TestCasePanel testCasePanel;
    private final CodePanel codePanel;
    private final ReportPanel reportPanel;
    private final JTabbedPane tabbedPane;

    public MainFrame() {
        super("Test Case Generator — IOI / ICPC");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);
        setBackground(UIStyle.LIGHT_BG);

        // ── Tạo các panel ────────────────────────
        problemPanel = new ProblemPanel();
        testCasePanel = new TestCasePanel();
        codePanel = new CodePanel();
        reportPanel = new ReportPanel();
        tabbedPane = new JTabbedPane();

        // Kết nối CodePanel với TestCasePanel
        codePanel.setTestCasePanel(testCasePanel);

        // ── Callback: khi sinh test xong → chuyển sang tab 2 ──
        problemPanel.setOnTestsGenerated((problem, tests) -> {
            testCasePanel.loadTests(problem, tests);
            reportPanel.setCurrentProblem(problem);
            tabbedPane.setSelectedIndex(1); // Chuyển sang tab Test Cases
        });

        problemPanel.setOnProblemSaved(() -> {
            Problem p = problemPanel.getCurrentProblem();
            if (p != null)
                reportPanel.setCurrentProblem(p);
        });

        // ── Tabs ─────────────────────────────────
        tabbedPane.setFont(UIStyle.BUTTON_FONT);
        tabbedPane.setBackground(UIStyle.PANEL_BG);
        tabbedPane.setForeground(UIStyle.DARK_TEXT);
        tabbedPane.addTab("Nhập Đề", problemPanel);
        tabbedPane.addTab("Test Cases", testCasePanel);
        tabbedPane.addTab("Sinh & Chạy Code", codePanel);
        tabbedPane.addTab("Báo Cáo", reportPanel);

        // Khi chuyển sang tab báo cáo → tự động refresh
        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 3) {
                reportPanel.refresh();
            }
        });

        // ── Menu bar ─────────────────────────────
        setJMenuBar(createMenuBar());

        // ── Layout ───────────────────────────────
        setLayout(new BorderLayout());
        add(tabbedPane, BorderLayout.CENTER);
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(UIStyle.PRIMARY_BLUE);
        menuBar.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER_SOFT, 1));

        // Menu Hệ thống
        JMenu menuSystem = new JMenu("Hệ thống");
        menuSystem.setForeground(UIStyle.DARK_TEXT);
        menuSystem.setFont(UIStyle.BUTTON_FONT);
        
        JMenuItem miSettings = new JMenuItem("Cài đặt...");
        
        miSettings.setForeground(UIStyle.DARK_TEXT);
        miSettings.addActionListener(e -> {
            new SettingsDialog(this).setVisible(true);
        });
        JMenuItem miExit = new JMenuItem("Thoát");
        
        miExit.setForeground(UIStyle.DARK_TEXT);
        miExit.addActionListener(e -> System.exit(0));
        menuSystem.add(miSettings);
        menuSystem.addSeparator();
        menuSystem.add(miExit);

        // Menu Đề bài
        JMenu menuProblem = new JMenu("Đề bài");
        menuProblem.setForeground(UIStyle.DARK_TEXT);
        menuProblem.setFont(UIStyle.BUTTON_FONT);
        
        JMenuItem miLoadProblem = new JMenuItem("Mở đề từ DB...");
        
        miLoadProblem.setForeground(UIStyle.DARK_TEXT);
        miLoadProblem.addActionListener(e -> loadProblemFromDB());
        menuProblem.add(miLoadProblem);

        // Menu Trợ giúp
        JMenu menuHelp = new JMenu("Trợ giúp");
        menuHelp.setForeground(UIStyle.DARK_TEXT);
        menuHelp.setFont(UIStyle.BUTTON_FONT);
        
        JMenuItem miAbout = new JMenuItem("Giới thiệu");
        
        miAbout.setForeground(UIStyle.DARK_TEXT);
        miAbout.addActionListener(e -> {
            JOptionPane.showMessageDialog(this,
                    "Test Case Generator v1.0\n\n"
                            + "Chương trình hỗ trợ sinh và đánh giá\n"
                            + "test cases cho đề thi IOI/ICPC.\n\n"
                            + "Sử dụng AI (OpenAI) để phân tích đề,\n"
                            + "sinh test, sinh code AC/WA/TLE.\n\n"
                            + "Công nghệ: Java Swing + SQL Server",
                    "Giới thiệu", JOptionPane.INFORMATION_MESSAGE);
        });
        menuHelp.add(miAbout);

        menuBar.add(menuSystem);
        menuBar.add(menuProblem);
        menuBar.add(menuHelp);
        return menuBar;
    }

    /** Chọn đề bài đã lưu từ DB. */
    private void loadProblemFromDB() {
        try {
            DatabaseService db = new DatabaseService();
            List<Problem> problems = db.getAllProblems();

            if (problems.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Chưa có đề bài nào trong DB.");
                return;
            }

            Problem selected = (Problem) JOptionPane.showInputDialog(
                    this, "Chọn đề bài:", "Mở đề từ DB",
                    JOptionPane.PLAIN_MESSAGE, null,
                    problems.toArray(), problems.get(0));

            if (selected != null) {
                problemPanel.loadProblem(selected);
                // Load test cases nếu có
                var tests = db.getTestCasesByProblem(selected.getId());
                if (!tests.isEmpty()) {
                    testCasePanel.loadTests(selected, tests);
                }
                reportPanel.setCurrentProblem(selected);
                tabbedPane.setSelectedIndex(0);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi kết nối DB: " + ex.getMessage()
                            + "\n\nVào Hệ thống → Cài đặt để cấu hình DB.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}


