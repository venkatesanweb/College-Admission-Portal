package com.college.admission.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiUploadRequest {
    @NotBlank(message = "PDF Base64 is required")
    private String pdfBase64;
    
    @NotBlank(message = "PDF File Name is required")
    private String pdfFileName;

    @NotBlank(message = "College name is required")
    private String collegeName;
}
