package com.testgen.model;

/** Đại diện cho một đề bài lập trình thi đấu. */
public class Problem {
    private int    id;
    private String title;
    private String description;   // Nội dung đề (raw text)
    private String analysisJson;  // JSON phân tích từ AI

    public Problem() {}
    public Problem(String title, String description) {
        this.title       = title;
        this.description = description;
    }

    public int    getId()            { return id; }
    public void   setId(int id)      { this.id = id; }

    public String getTitle()                  { return title; }
    public void   setTitle(String title)      { this.title = title; }

    public String getDescription()                     { return description; }
    public void   setDescription(String description)   { this.description = description; }

    public String getAnalysisJson()                    { return analysisJson; }
    public void   setAnalysisJson(String analysisJson) { this.analysisJson = analysisJson; }

    @Override
    public String toString() { return (id > 0 ? "[" + id + "] " : "") + title; }
}
