package com.college.admission.dto.request;

public class AiChatRequest {
    private String pdfBase64;
    private String pdfFileName;
    private String question;
    private String prompt;
    private String collegeName;

    public AiChatRequest() {}

    public AiChatRequest(String pdfBase64, String pdfFileName, String question, String prompt, String collegeName) {
        this.pdfBase64 = pdfBase64;
        this.pdfFileName = pdfFileName;
        this.question = question;
        this.prompt = prompt;
        this.collegeName = collegeName;
    }

    public String getPdfBase64() { return pdfBase64; }
    public void setPdfBase64(String pdfBase64) { this.pdfBase64 = pdfBase64; }

    public String getPdfFileName() { return pdfFileName; }
    public void setPdfFileName(String pdfFileName) { this.pdfFileName = pdfFileName; }

    public String getQuestion() {
        if (question != null && !question.trim().isEmpty()) return question;
        if (prompt != null && !prompt.trim().isEmpty()) return prompt;
        return "";
    }
    public void setQuestion(String question) { this.question = question; }

    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }

    public String getCollegeName() {
        if (collegeName != null && !collegeName.trim().isEmpty()) return collegeName;
        return "College Admission Portal";
    }
    public void setCollegeName(String collegeName) { this.collegeName = collegeName; }
}
