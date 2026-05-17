package com.testgen.model;

/** Kết quả khi chạy một đoạn code trên một test case. */
public class ExecutionResult {
    public enum Verdict { AC, WA, TLE, RE, CE, UNKNOWN }

    private Verdict verdict  = Verdict.UNKNOWN;
    private String  actualOutput = "";
    private long    timeMs       = 0;
    private String  errorMsg     = "";

    public ExecutionResult() {}
    public ExecutionResult(Verdict verdict, String actualOutput, long timeMs) {
        this.verdict      = verdict;
        this.actualOutput = actualOutput;
        this.timeMs       = timeMs;
    }

    public Verdict getVerdict()                  { return verdict; }
    public void    setVerdict(Verdict verdict)   { this.verdict = verdict; }

    public String  getActualOutput()             { return actualOutput; }
    public void    setActualOutput(String s)     { this.actualOutput = s; }

    public long    getTimeMs()                   { return timeMs; }
    public void    setTimeMs(long t)             { this.timeMs = t; }

    public String  getErrorMsg()                 { return errorMsg; }
    public void    setErrorMsg(String s)         { this.errorMsg = s; }

    /** Màu hiển thị verdict. */
    public java.awt.Color getVerdictColor() {
        switch (verdict) {
            case AC:      return new java.awt.Color(0, 150, 0);
            case WA:      return new java.awt.Color(200, 0, 0);
            case TLE:     return new java.awt.Color(200, 100, 0);
            case RE:
            case CE:      return new java.awt.Color(150, 0, 150);
            default:      return java.awt.Color.GRAY;
        }
    }
}
