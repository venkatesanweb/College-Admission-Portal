package com.college.admission.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiChatRequest {
    private String pdfBase64;
    private String pdfFileName;

    @NotBlank(message = "Question is required")
    private String question;

    @NotBlank(message = "College name is required")
    private String collegeName;
}
