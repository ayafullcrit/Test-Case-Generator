package com.testgen.service;

import com.testgen.config.AppConfig;
import com.testgen.model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Thao tác CRUD với SQL Server cho 3 bảng: problems, test_cases,
 * execution_results.
 * Sử dụng JDBC thuần, không ORM.
 */
public class DatabaseService {

    // ══════════════════════════════════════════════════════════════
    // Kết nối
    // ══════════════════════════════════════════════════════════════

    /** Tạo connection mới từ cấu hình trong AppConfig. */
    private Connection getConnection() throws SQLException {
        AppConfig cfg = AppConfig.getInstance();
        if (cfg.isDbWindowsAuth()) {
            return DriverManager.getConnection(cfg.getJdbcUrl());
        }
        return DriverManager.getConnection(cfg.getJdbcUrl(), cfg.getDbUser(), cfg.getDbPassword());
    }

    /** Kiểm tra kết nối DB có hoạt động không. */
    public boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /** Trả về thông báo lỗi kết nối (nếu có). */
    public String testConnectionMessage() {
        try (Connection conn = getConnection()) {
            return "Kết nối thành công: " + conn.getMetaData().getURL();
        } catch (SQLException e) {
            return "Lỗi kết nối: " + e.getMessage();
        }
    }

    // ══════════════════════════════════════════════════════════════
    // PROBLEMS
    // ══════════════════════════════════════════════════════════════

    /** Lưu đề bài mới, trả về ID vừa tạo. */
    public int saveProblem(Problem p) throws SQLException {
        String sql = "INSERT INTO problems (title, description, analysis_json) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, p.getTitle());
            ps.setNString(2, p.getDescription());
            ps.setNString(3, p.getAnalysisJson());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    p.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    /** Cập nhật analysis_json cho đề bài đã có. */
    public void updateProblemAnalysis(int problemId, String analysisJson) throws SQLException {
        String sql = "UPDATE problems SET analysis_json = ? WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, analysisJson);
            ps.setInt(2, problemId);
            ps.executeUpdate();
        }
    }

    /** Lấy danh sách tất cả đề bài (mới nhất trước). */
    public List<Problem> getAllProblems() throws SQLException {
        String sql = "SELECT id, title, description, analysis_json FROM problems ORDER BY id DESC";
        List<Problem> list = new ArrayList<>();
        try (Connection conn = getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Problem p = new Problem();
                p.setId(rs.getInt("id"));
                p.setTitle(rs.getNString("title"));
                p.setDescription(rs.getNString("description"));
                p.setAnalysisJson(rs.getNString("analysis_json"));
                list.add(p);
            }
        }
        return list;
    }

    /** Lấy một đề bài theo ID. */
    public Problem getProblemById(int id) throws SQLException {
        String sql = "SELECT id, title, description, analysis_json FROM problems WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Problem p = new Problem();
                    p.setId(rs.getInt("id"));
                    p.setTitle(rs.getNString("title"));
                    p.setDescription(rs.getNString("description"));
                    p.setAnalysisJson(rs.getNString("analysis_json"));
                    return p;
                }
            }
        }
        return null;
    }

    /** Xóa đề bài (cascade xóa luôn test_cases và execution_results). */
    public void deleteProblem(int id) throws SQLException {
        String sql = "DELETE FROM problems WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ══════════════════════════════════════════════════════════════
    // TEST CASES
    // ══════════════════════════════════════════════════════════════

    /** Lưu một test case, trả về ID vừa tạo. */
    public int saveTestCase(TestCase tc) throws SQLException {
        String sql = "INSERT INTO test_cases (problem_id, input_data, expected_output, case_type, description) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, tc.getProblemId());
            ps.setNString(2, tc.getInput());
            ps.setNString(3, tc.getExpectedOutput());
            ps.setNString(4, tc.getType() != null ? tc.getType().name() : "RANDOM");
            ps.setNString(5, tc.getDescription());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    tc.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    /** Lưu nhiều test cases cùng lúc (batch insert). */
    public void saveTestCases(List<TestCase> cases, int problemId) throws SQLException {
        String sql = "INSERT INTO test_cases "
                + "(problem_id, input_data, expected_output, case_type, description) "
                + "OUTPUT INSERTED.id " // ← SQL Server syntax lấy ID
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = getConnection()) {
            int i = 0;
            for (TestCase tc : cases) {
                tc.setProblemId(problemId);
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, problemId);
                    ps.setNString(2, tc.getInput());
                    ps.setNString(3, tc.getExpectedOutput());
                    ps.setNString(4, tc.getType() != null ? tc.getType().name() : "RANDOM");
                    ps.setNString(5, tc.getDescription());

                    // OUTPUT INSERTED.id trả về qua executeQuery thay vì executeUpdate
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            tc.setId(rs.getInt(1));
                        }
                    }
                }
                i++;
            }
        }
    }

    /** Lấy tất cả test cases của một đề bài. */
    public List<TestCase> getTestCasesByProblem(int problemId) throws SQLException {
        String sql = "SELECT id, problem_id, input_data, expected_output, case_type, description "
                + "FROM test_cases WHERE problem_id = ? ORDER BY id";
        List<TestCase> list = new ArrayList<>();
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, problemId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TestCase tc = new TestCase();
                    tc.setId(rs.getInt("id"));
                    tc.setProblemId(rs.getInt("problem_id"));
                    tc.setInput(rs.getNString("input_data"));
                    tc.setExpectedOutput(rs.getNString("expected_output"));
                    String typeStr = rs.getNString("case_type");
                    try {
                        tc.setType(TestCase.Type.valueOf(typeStr));
                    } catch (Exception e) {
                        tc.setType(TestCase.Type.RANDOM);
                    }
                    tc.setDescription(rs.getNString("description"));
                    list.add(tc);
                }
            }
        }
        return list;
    }

    /** Cập nhật expected output cho một test case (sau khi chạy code AC). */
    public void updateTestCaseOutput(int testCaseId, String expectedOutput) throws SQLException {
        String sql = "UPDATE test_cases SET expected_output = ? WHERE id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, expectedOutput);
            ps.setInt(2, testCaseId);
            ps.executeUpdate();
        }
    }

    /** Xóa tất cả test cases của một đề bài. */
    public void deleteTestCasesByProblem(int problemId) throws SQLException {
        String sql = "DELETE FROM test_cases WHERE problem_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, problemId);
            ps.executeUpdate();
        }
    }

    // ══════════════════════════════════════════════════════════════
    // EXECUTION RESULTS
    // ══════════════════════════════════════════════════════════════

    /**
     * Lưu kết quả đánh giá: bao nhiêu test pass khi chạy 1 loại code.
     * 
     * @param problemId   ID đề bài
     * @param codeType    "AC" / "WA" / "TLE"
     * @param code        source code đã chạy
     * @param passCount   số test pass
     * @param totalCount  tổng số test
     * @param detailsJson JSON mảng chi tiết từng test [{testId, verdict, timeMs},
     *                    ...]
     */
    public int saveExecutionResult(int problemId, String codeType, String code,
            int passCount, int totalCount, String detailsJson) throws SQLException {
        String sql = "INSERT INTO execution_results (problem_id, code_type, code_content, "
                + "pass_count, total_count, details_json) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, problemId);
            ps.setNString(2, codeType);
            ps.setNString(3, code);
            ps.setInt(4, passCount);
            ps.setInt(5, totalCount);
            ps.setNString(6, detailsJson);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next())
                    return rs.getInt(1);
            }
        }
        return -1;
    }

    /** Lấy tất cả kết quả chạy code của một đề bài. */
    public List<String[]> getExecutionResults(int problemId) throws SQLException {
        String sql = "SELECT id, code_type, pass_count, total_count, details_json, created_at "
                + "FROM execution_results WHERE problem_id = ? ORDER BY id DESC";
        List<String[]> list = new ArrayList<>();
        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, problemId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new String[] {
                            String.valueOf(rs.getInt("id")),
                            rs.getNString("code_type"),
                            rs.getInt("pass_count") + "/" + rs.getInt("total_count"),
                            rs.getNString("details_json"),
                            rs.getString("created_at")
                    });
                }
            }
        }
        return list;
    }
}
