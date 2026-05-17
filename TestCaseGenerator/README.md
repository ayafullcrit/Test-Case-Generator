# Test Case Generator (IOI/ICPC Support Tool)

Dự án là một ứng dụng desktop mạnh mẽ giúp tự động hóa quy trình phân tích đề bài, sinh bộ test case và đánh giá chất lượng đề thi lập trình thi đấu (Competitive Programming) theo chuẩn IOI/ICPC.

## 🌟 Tính năng chính

1.  **Nhập đề đa năng:** Hỗ trợ nhập đề bài bằng văn bản trực tiếp hoặc tải ảnh đề bài (hỗ trợ OCR qua AI để trích xuất nội dung).
2.  **Phân tích thông minh:** Sử dụng AI (Google Gemini) để phân tích cấu trúc đề, xác định các ràng buộc (constraints) và định dạng Input/Output.
3.  **Sinh Test Case tự động:** Tự động tạo bộ test đa dạng bao gồm:
    *   **EDGE:** Các trường hợp biên (n=0, n=max, số âm...).
    *   **RANDOM:** Các trường hợp ngẫu nhiên để kiểm tra độ phủ.
    *   **SPECIAL:** Các trường hợp đặc biệt gây bẫy logic.
4.  **Đánh giá mã nguồn:**
    *   Tự động sinh code mẫu AC (Correct), WA (Wrong), TLE (Slow) bằng AI.
    *   Biên dịch C++ (g++) và thực thi trong môi trường sandbox có giới hạn thời gian.
    *   So sánh kết quả để đánh giá độ mạnh của bộ test.
5.  **Báo cáo & Thống kê:** Xuất báo cáo tổng hợp về hiệu quả của bộ test đã sinh.

## 🛠 Công nghệ sử dụng

*   **Ngôn ngữ:** Java 11/17+.
*   **Giao diện:** Java Swing (FlatLaf/System Look & Feel).
*   **Dữ liệu:** Microsoft SQL Server (Lưu trữ đề bài và kết quả).
*   **Trí tuệ nhân tạo:** Google Gemini API (Model: gemini-1.5-flash).
*   **Công cụ biên dịch:** G++ (MinGW/GCC).

## 📁 Cấu trúc Project

```text
com.testgen
├── Main.java               # Điểm khởi chạy ứng dụng
├── config
│   └── AppConfig.java      # Quản lý cấu hình (API Key, DB, Compiler)
├── model
│   ├── Problem.java        # Đối tượng đề bài
│   ├── TestCase.java       # Đối tượng test case
│   └── ExecutionResult.java # Kết quả thực thi code
├── service
│   ├── AIService.java      # Xử lý gọi Gemini API (Phân tích, Sinh test/code)
│   ├── DatabaseService.java# Thao tác CRUD với SQL Server
│   └── CodeRunnerService.java# Biên dịch và chạy sandbox C++
└── gui
    ├── MainFrame.java      # Cửa sổ chính (Tabbed Pane)
    ├── ProblemPanel.java   # Tab 1: Nhập và phân tích đề
    ├── TestCasePanel.java  # Tab 2: Quản lý danh sách test
    ├── CodePanel.java      # Tab 3: Sinh code và chạy thử nghiệm
    ├── ReportPanel.java    # Tab 4: Thống kê và xuất báo cáo
    └── SettingsDialog.java # Cửa sổ cài đặt hệ thống
```

## ⚙️ Hướng dẫn cài đặt

### 1. Database
*   Cài đặt SQL Server (Express hoặc bản đầy đủ).
*   Chạy file `sql/schema.sql` để tạo Database `TestCaseDB` và các bảng cần thiết.

### 2. AI API Key
*   Truy cập [Google AI Studio](https://aistudio.google.com/) để lấy API Key miễn phí.
*   Mở ứng dụng -> Hệ thống -> Cài đặt -> Dán Key vào tab AI.

### 3. C++ Compiler
*   Cài đặt MinGW-w64 (đảm bảo lệnh `g++` có thể chạy từ CMD).
*   Nếu `g++` không nằm trong PATH, hãy trỏ đường dẫn trực tiếp trong phần Cài đặt của ứng dụng.

## 🚀 Hướng dẫn sử dụng nhanh

1.  **Tab 1:** Dán đề bài -> Nhấn **Lưu Đề** -> Nhấn **Phân Tích Đề**.
2.  **Tab 1:** Nhập số lượng test cần sinh -> Nhấn **Sinh Test Case**.
3.  **Tab 3:** Nhấn **Sinh Code AC** -> **Biên dịch & Chạy** để tạo kết quả mẫu (Expected Output).
4.  **Tab 3:** Thử sinh code **WA** hoặc **TLE** rồi chạy để xem bộ test có bắt được lỗi không.
5.  **Tab 4:** Xem báo cáo tổng hợp và xuất ra file `.txt` nếu cần.

---
*Phát triển bởi Đội ngũ TestGen - Hỗ trợ giáo viên và lập trình viên chuyên nghiệp.*
