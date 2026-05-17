package com.testgen.service;

import com.testgen.config.AppConfig;
import com.testgen.model.ExecutionResult;
import com.testgen.model.ExecutionResult.Verdict;
import com.testgen.model.TestCase;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Biên dịch code C++ và thực thi trên các test case.
 * Sử dụng ProcessBuilder để gọi g++ và chạy file .exe.
 *
 * Luồng hoạt động:
 *   1. compile(sourceCode) → tạo file .cpp, gọi g++ → trả về đường dẫn .exe
 *   2. execute(exePath, input, timeLimit) → chạy .exe, đo thời gian → trả về output + time
 *   3. judge(expected, actual) → so sánh output → AC hoặc WA
 *   4. runAllTests(code, testCases, timeLimit) → chạy trên toàn bộ test → danh sách kết quả
 */
public class CodeRunnerService {

    /** Thư mục tạm để lưu file .cpp và .exe */
    private final Path workDir;

    public CodeRunnerService() {
        // Tạo thư mục tạm trong thư mục người dùng
        workDir = Paths.get(System.getProperty("user.home"), ".testgen", "workspace");
        try {
            Files.createDirectories(workDir);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  1. BIÊN DỊCH
    // ══════════════════════════════════════════════════════════════

    /**
     * Biên dịch code C++ thành file .exe.
     * @param sourceCode  nội dung source code C++
     * @param fileName    tên file (vd: "ac_solution", "wa_solution")
     * @return đường dẫn tuyệt đối tới file .exe, hoặc null nếu CE
     */
    public CompileResult compile(String sourceCode, String fileName) {
        try {
            // Ghi source code ra file .cpp
            Path cppFile = workDir.resolve(fileName + ".cpp");
            Path exeFile = workDir.resolve(fileName + ".exe");
            Files.writeString(cppFile, sourceCode, StandardCharsets.UTF_8);

            // Gọi g++ để biên dịch
            String gpp = AppConfig.getInstance().getGppPath();
            ProcessBuilder pb = new ProcessBuilder(
                gpp,
                "-o", exeFile.toString(),
                "-O2",                      // Tối ưu hóa cơ bản
                "-std=c++17",               // Chuẩn C++17
                cppFile.toString()
            );
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String output = readStream(process.getInputStream());
            boolean finished = process.waitFor(30, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();
                return new CompileResult(false, "Biên dịch quá lâu (timeout 30s).");
            }

            if (process.exitValue() != 0) {
                return new CompileResult(false, "Compile Error:\n" + output);
            }

            return new CompileResult(true, exeFile.toString());

        } catch (Exception e) {
            return new CompileResult(false, "Lỗi hệ thống: " + e.getMessage());
        }
    }

    /** Kết quả biên dịch. */
    public static class CompileResult {
        public final boolean success;
        public final String  message;  // Nếu success → đường dẫn exe; Nếu fail → thông báo lỗi
        public CompileResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  2. THỰC THI
    // ══════════════════════════════════════════════════════════════

    /**
     * Chạy file .exe với input cho trước, giới hạn thời gian.
     * @param exePath     đường dẫn file .exe
     * @param input       dữ liệu input (ghi vào stdin)
     * @param timeLimitMs thời gian tối đa (milli giây)
     * @return ExecutionResult chứa output + thời gian + verdict sơ bộ (TLE/RE/UNKNOWN)
     */
    public ExecutionResult execute(String exePath, String input, int timeLimitMs) {
        ExecutionResult result = new ExecutionResult();

        try {
            ProcessBuilder pb = new ProcessBuilder(exePath);
            pb.redirectErrorStream(false);

            long startTime = System.currentTimeMillis();
            Process process = pb.start();

            // Ghi input vào stdin (trong thread riêng để tránh deadlock)
            Thread writerThread = new Thread(() -> {
                try (OutputStream os = process.getOutputStream()) {
                    if (input != null) {
                        os.write(input.getBytes(StandardCharsets.UTF_8));
                        os.flush();
                    }
                } catch (IOException ignored) {}
            });
            writerThread.start();

            // Đợi process kết thúc hoặc quá thời gian
            boolean finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
            long duration = System.currentTimeMillis() - startTime;

            if (!finished) {
                // Quá thời gian → TLE
                process.destroyForcibly();
                writerThread.interrupt();
                result.setVerdict(Verdict.TLE);
                result.setTimeMs(duration);
                result.setErrorMsg("Vượt quá thời gian: " + timeLimitMs + "ms");
                return result;
            }

            // Đọc stdout
            String stdout = readStream(process.getInputStream());
            // Đọc stderr (nếu có runtime error)
            String stderr = readStream(process.getErrorStream());

            result.setTimeMs(duration);
            result.setActualOutput(stdout.trim());

            if (process.exitValue() != 0) {
                // Runtime Error
                result.setVerdict(Verdict.RE);
                result.setErrorMsg("Exit code: " + process.exitValue()
                                 + (stderr.isEmpty() ? "" : "\n" + stderr));
            } else {
                // Chạy thành công, chờ so sánh output để xác định AC/WA
                result.setVerdict(Verdict.UNKNOWN);
            }

        } catch (Exception e) {
            result.setVerdict(Verdict.RE);
            result.setErrorMsg("Lỗi khi chạy: " + e.getMessage());
        }

        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  3. SO SÁNH OUTPUT (JUDGE)
    // ══════════════════════════════════════════════════════════════

    /**
     * So sánh output thực tế với expected output.
     * Bỏ qua khoảng trắng thừa ở cuối dòng và dòng trống cuối cùng.
     * @return AC nếu giống, WA nếu khác
     */
    public Verdict judge(String expected, String actual) {
        if (expected == null || actual == null) return Verdict.WA;

        String e = normalize(expected);
        String a = normalize(actual);

        return e.equals(a) ? Verdict.AC : Verdict.WA;
    }

    /** Chuẩn hóa output: trim từng dòng, bỏ dòng trống cuối. */
    private String normalize(String s) {
        if (s == null) return "";
        String[] lines = s.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int lastNonEmpty = -1;

        for (int i = 0; i < lines.length; i++) {
            lines[i] = lines[i].trim();
            if (!lines[i].isEmpty()) lastNonEmpty = i;
        }

        for (int i = 0; i <= lastNonEmpty; i++) {
            if (i > 0) sb.append("\n");
            sb.append(lines[i]);
        }
        return sb.toString();
    }

    // ══════════════════════════════════════════════════════════════
    //  4. CHẠY TOÀN BỘ TEST CASES
    // ══════════════════════════════════════════════════════════════

    /**
     * Biên dịch code và chạy trên danh sách test cases.
     * Trả về danh sách ExecutionResult tương ứng từng test.
     *
     * @param sourceCode  source code C++
     * @param codeLabel   nhãn file (vd: "ac", "wa", "tle") — dùng làm tên file
     * @param testCases   danh sách test case (cần có input + expectedOutput)
     * @param timeLimitMs thời gian giới hạn mỗi test (ms)
     * @return danh sách kết quả, thứ tự tương ứng testCases
     */
    public List<ExecutionResult> runAllTests(String sourceCode, String codeLabel,
                                              List<TestCase> testCases, int timeLimitMs) {
        List<ExecutionResult> results = new ArrayList<>();

        // Bước 1: Biên dịch
        CompileResult cr = compile(sourceCode, codeLabel);
        if (!cr.success) {
            // Compile Error → tất cả test đều CE
            for (int i = 0; i < testCases.size(); i++) {
                ExecutionResult er = new ExecutionResult();
                er.setVerdict(Verdict.CE);
                er.setErrorMsg(cr.message);
                results.add(er);
            }
            return results;
        }

        String exePath = cr.message;

        // Bước 2: Chạy từng test
        for (TestCase tc : testCases) {
            ExecutionResult er = execute(exePath, tc.getInput(), timeLimitMs);

            // Bước 3: Nếu chạy xong (không TLE/RE/CE), so sánh output
            if (er.getVerdict() == Verdict.UNKNOWN) {
                Verdict v = judge(tc.getExpectedOutput(), er.getActualOutput());
                er.setVerdict(v);
            }

            results.add(er);
        }

        // Dọn file exe sau khi chạy xong
        cleanup(codeLabel);

        return results;
    }

    /**
     * Chạy code AC trên danh sách test để TẠO expected output.
     * Khác với runAllTests: không so sánh mà lấy output làm chuẩn.
     * @return danh sách output tương ứng từng test, null nếu CE/RE/TLE
     */
    public List<String> generateExpectedOutputs(String acCode, List<TestCase> testCases, int timeLimitMs) {
        List<String> outputs = new ArrayList<>();

        CompileResult cr = compile(acCode, "oracle_ac");
        if (!cr.success) return null;

        String exePath = cr.message;

        for (TestCase tc : testCases) {
            ExecutionResult er = execute(exePath, tc.getInput(), timeLimitMs);
            if (er.getVerdict() == Verdict.TLE || er.getVerdict() == Verdict.RE) {
                outputs.add(null);  // Test này không chạy được
            } else {
                outputs.add(er.getActualOutput());
            }
        }

        cleanup("oracle_ac");
        return outputs;
    }

    // ══════════════════════════════════════════════════════════════
    //  HELPERS
    // ══════════════════════════════════════════════════════════════

    /** Đọc toàn bộ InputStream thành String. */
    private String readStream(InputStream is) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(line);
            }
            return sb.toString();
        }
    }

    /** Xóa file .cpp và .exe tạm. */
    private void cleanup(String fileName) {
        try {
            Files.deleteIfExists(workDir.resolve(fileName + ".cpp"));
            Files.deleteIfExists(workDir.resolve(fileName + ".exe"));
        } catch (IOException ignored) {}
    }
}
