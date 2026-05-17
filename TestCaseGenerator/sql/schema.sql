-- ============================================================
-- Schema cho Test Case Generator
-- Chạy file này trên SQL Server để tạo database
-- ============================================================

-- Tạo database (nếu chưa có)
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = 'TestCaseDB')
    CREATE DATABASE TestCaseDB;
GO

USE TestCaseDB;
GO

-- ── Bảng lưu đề bài ─────────────────────────────────────────
IF NOT EXISTS (SELECT * FROM sysobjects WHERE name='problems' AND xtype='U')
CREATE TABLE problems (
    id            INT IDENTITY(1,1) PRIMARY KEY,
    title         NVARCHAR(500)    NOT NULL DEFAULT N'Untitled',
    description   NVARCHAR(MAX)    NOT NULL,
    analysis_json NVARCHAR(MAX)    NULL,
    created_at    DATETIME         DEFAULT GETDATE()
);
GO

-- ── Bảng lưu test cases ─────────────────────────────────────
IF NOT EXISTS (SELECT * FROM sysobjects WHERE name='test_cases' AND xtype='U')
CREATE TABLE test_cases (
    id              INT IDENTITY(1,1) PRIMARY KEY,
    problem_id      INT              NOT NULL,
    input_data      NVARCHAR(MAX)    NOT NULL,
    expected_output NVARCHAR(MAX)    NULL,
    case_type       NVARCHAR(20)     NOT NULL DEFAULT 'RANDOM',  -- EDGE|RANDOM|SPECIAL
    description     NVARCHAR(500)    NULL,
    created_at      DATETIME         DEFAULT GETDATE(),
    FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE
);
GO

-- ── Bảng lưu kết quả chạy code ──────────────────────────────
IF NOT EXISTS (SELECT * FROM sysobjects WHERE name='execution_results' AND xtype='U')
CREATE TABLE execution_results (
    id           INT IDENTITY(1,1) PRIMARY KEY,
    problem_id   INT              NOT NULL,
    code_type    NVARCHAR(10)     NOT NULL,   -- AC | WA | TLE | CHECKER
    language     NVARCHAR(10)     NOT NULL DEFAULT 'CPP',
    code_content NVARCHAR(MAX)    NOT NULL,
    pass_count   INT              NOT NULL DEFAULT 0,
    total_count  INT              NOT NULL DEFAULT 0,
    details_json NVARCHAR(MAX)    NULL,       -- JSON chi tiết từng test
    created_at   DATETIME         DEFAULT GETDATE(),
    FOREIGN KEY (problem_id) REFERENCES problems(id) ON DELETE CASCADE
);
GO

PRINT N'Database schema created successfully.';
GO
