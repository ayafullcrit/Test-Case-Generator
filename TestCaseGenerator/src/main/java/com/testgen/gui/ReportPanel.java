package com.testgen.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.testgen.model.Problem;
import com.testgen.service.DatabaseService;

/**
 * Tab 4: Báo cáo kết quả đánh giá bộ test.
 */
public class ReportPanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTextArea txtReport;
    private final JLabel lblStatus;
    private final DatabaseService dbService = new DatabaseService();

    private Problem currentProblem;

    public ReportPanel() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(UIStyle.LIGHT_BG);

        // ── Toolbar ───────────────────────────────
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        UIStyle.styleToolbar(toolbar);
        
        JButton btnRefresh = UIStyle.createPrimaryButton("Tải lại");
        JButton btnExport  = UIStyle.createSuccessButton("Xuất báo cáo (.txt)");
        UIStyle.setButtonIcon(btnRefresh, "FileChooser.upFolderIcon");
        UIStyle.setButtonIcon(btnExport, "FileView.floppyDriveIcon");
        toolbar.add(btnRefresh);
        toolbar.add(btnExport);

        // ── Bảng tổng hợp ────────────────────────
        String[] cols = {"#", "Loại Code", "Kết quả (pass/total)", "Thời gian"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(tableModel);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.setBackground(UIStyle.SURFACE_BG);
        table.setForeground(UIStyle.DARK_TEXT);
        table.setFont(UIStyle.NORMAL_FONT);
        table.setRowHeight(24);

        // Tô màu cột kết quả
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                if (!sel && v != null) {
                    String s = v.toString();
                    // Nếu pass == total → xanh, nếu không → đỏ
                    if (s.contains("/")) {
                        String[] parts = s.split("/");
                        try {
                            int pass = Integer.parseInt(parts[0].trim());
                            int total = Integer.parseInt(parts[1].trim());
                            c.setForeground(pass == total ? UIStyle.STATUS_SUCCESS : UIStyle.STATUS_ERROR);
                        } catch (Exception e) {
                            c.setForeground(UIStyle.DARK_TEXT);
                        }
                    }
                    c.setFont(c.getFont().deriveFont(Font.BOLD));
                }
                return c;
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(0, 200));

        // ── Báo cáo text ─────────────────────────
        JPanel reportPanel = new JPanel(new BorderLayout());
        reportPanel.setBackground(UIStyle.PANEL_BG);
        reportPanel.setBorder(UIStyle.createSectionBorder("Báo cáo tổng hợp"));
        txtReport = new JTextArea();
        txtReport.setEditable(false);
        txtReport.setFont(UIStyle.MONO_FONT);
        txtReport.setBackground(UIStyle.SURFACE_BG);
        txtReport.setForeground(UIStyle.DARK_TEXT);
        reportPanel.add(new JScrollPane(txtReport), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, reportPanel);
        split.setResizeWeight(0.4);

        lblStatus = new JLabel("Chưa có dữ liệu.");
        lblStatus.setFont(UIStyle.NORMAL_FONT);
        lblStatus.setForeground(UIStyle.DARK_TEXT);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));

        add(toolbar,  BorderLayout.NORTH);
        add(split,    BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        // ── Sự kiện ──────────────────────────────
        btnRefresh.addActionListener(e -> refresh());
        btnExport.addActionListener(e -> exportReport());
    }

    public void setCurrentProblem(Problem p) {
        this.currentProblem = p;
        refresh();
    }

    /** Tải kết quả từ DB và tạo báo cáo. */
    public void refresh() {
        if (currentProblem == null) return;

        try {
            List<String[]> results = dbService.getExecutionResults(currentProblem.getId());

            tableModel.setRowCount(0);
            for (int i = 0; i < results.size(); i++) {
                String[] r = results.get(i);
                tableModel.addRow(new Object[] {
                    i + 1,
                    r[1],   // code_type
                    r[2],   // pass/total
                    r[4]    // created_at
                });
            }

            // Tạo báo cáo text
            generateReport(results);
            lblStatus.setText("Đã tải " + results.size() + " lượt đánh giá.");

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage());
        }
    }

    /** Sinh báo cáo dạng text từ dữ liệu. */
    private void generateReport(List<String[]> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════\n");
        sb.append("  BÁO CÁO ĐÁNH GIÁ BỘ TEST CASE\n");
        sb.append("═══════════════════════════════════════\n\n");
        sb.append("Đề bài: ").append(currentProblem.getTitle()).append("\n");
        sb.append("ID    : ").append(currentProblem.getId()).append("\n\n");

        if (results.isEmpty()) {
            sb.append("(Chưa có kết quả đánh giá nào)\n");
        } else {
            sb.append(String.format("%-5s %-12s %-15s %s\n", "#", "Loại", "Kết quả", "Thời gian"));
            sb.append("───── ──────────── ─────────────── ──────────────────\n");

            for (int i = 0; i < results.size(); i++) {
                String[] r = results.get(i);
                sb.append(String.format("%-5d %-12s %-15s %s\n",
                    i + 1, r[1], r[2], r[4]));
            }

            sb.append("\n── PHÂN TÍCH ──────────────────────────\n");

            // Tìm kết quả AC, WA, TLE
            boolean hasAC = false, hasWATest = false, hasTLETest = false;
            for (String[] r : results) {
                String type  = r[1]; // code_type
                String score = r[2]; // pass/total
                String[] parts = score.split("/");
                int pass  = Integer.parseInt(parts[0].trim());
                int total = Integer.parseInt(parts[1].trim());

                if ("AC".equals(type) && pass == total) {
                    hasAC = true;
                    sb.append("✅ Code AC pass ").append(pass).append("/").append(total)
                      .append(" → Bộ test hợp lệ (format đúng)\n");
                }
                if ("WA".equals(type) || "TESTED".equals(type)) {
                    if (pass < total) {
                        hasWATest = true;
                        int caught = total - pass;
                        sb.append("✅ Phát hiện ").append(caught).append("/").append(total)
                          .append(" lỗi WA → Bộ test phát hiện được code sai\n");
                    } else {
                        sb.append("⚠️ Code lỗi vẫn pass hết → Bộ test có thể yếu\n");
                    }
                }
                if ("TLE".equals(type)) {
                    if (pass < total) {
                        hasTLETest = true;
                        sb.append("✅ ").append(total - pass).append("/").append(total)
                          .append(" test gây TLE → Bộ test đủ nặng\n");
                    }
                }
            }

            sb.append("\n── KẾT LUẬN ───────────────────────────\n");
            if (hasAC && hasWATest && hasTLETest) {
                sb.append("🏆 Bộ test ĐỦ MẠNH: đúng format, bắt lỗi logic, đủ nặng.\n");
            } else if (hasAC) {
                sb.append("⚠️ Bộ test CẦN KIỂM TRA THÊM:\n");
                if (!hasWATest) sb.append("   - Chưa kiểm tra với code WA\n");
                if (!hasTLETest) sb.append("   - Chưa kiểm tra với code TLE\n");
            } else {
                sb.append("❌ Chưa đủ dữ liệu để đánh giá. Cần chạy thêm test.\n");
            }
        }

        txtReport.setText(sb.toString());
    }

    /** Xuất báo cáo ra file .txt */
    private void exportReport() {
        String content = txtReport.getText();
        if (content.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có báo cáo để xuất.");
            return;
        }

        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("report_" + (currentProblem != null ? currentProblem.getId() : "0") + ".txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                java.nio.file.Files.writeString(fc.getSelectedFile().toPath(), content);
                JOptionPane.showMessageDialog(this, "Đã xuất: " + fc.getSelectedFile().getName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage());
            }
        }
    }
}

