package com.testgen.model;

/** Đại diện cho một test case (input + expected output). */
public class TestCase {
    public enum Type { EDGE, RANDOM, SPECIAL }

    private int    id;
    private int    problemId;
    private String input;
    private String expectedOutput;
    private Type   type;
    private String description;

    public TestCase() {}
    public TestCase(String input, String expectedOutput, Type type) {
        this.input          = input;
        this.expectedOutput = expectedOutput;
        this.type           = type;
    }

    public int    getId()                        { return id; }
    public void   setId(int id)                  { this.id = id; }

    public int    getProblemId()                 { return problemId; }
    public void   setProblemId(int problemId)    { this.problemId = problemId; }

    public String getInput()                     { return input; }
    public void   setInput(String input)         { this.input = input; }

    public String getExpectedOutput()                          { return expectedOutput; }
    public void   setExpectedOutput(String expectedOutput)     { this.expectedOutput = expectedOutput; }

    public Type   getType()                      { return type; }
    public void   setType(Type type)             { this.type = type; }

    public String getDescription()               { return description; }
    public void   setDescription(String d)       { this.description = d; }

    /** Tóm tắt input để hiển thị trong bảng (tối đa 60 ký tự). */
    public String getInputPreview() {
        if (input == null) return "";
        String s = input.replace("\n", " ").replace("\r", "");
        return s.length() > 60 ? s.substring(0, 57) + "..." : s;
    }
}
