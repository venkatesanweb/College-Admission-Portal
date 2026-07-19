package com.college.admission.controller;

import com.college.admission.dto.request.AiChatRequest;
import com.college.admission.dto.response.ApiResponse;
import com.college.admission.entity.User;
import com.college.admission.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final com.college.admission.repository.CollegeRepository collegeRepository;

    @org.springframework.web.bind.annotation.GetMapping("/context")
    public ResponseEntity<ApiResponse<java.util.Map<String, String>>> getAiContext(@AuthenticationPrincipal User user) {
        if (user == null || user.getCollege() == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("College not found for user"));
        }
        var collegeOpt = collegeRepository.findById(user.getCollege().getId());
        if (collegeOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("College not found"));
        }
        var college = collegeOpt.get();
        java.util.Map<String, String> response = new java.util.HashMap<>();
        response.put("pdfFileName", college.getProspectusFileName());
        response.put("pdfBase64", college.getProspectusPdfBase64());
        return ResponseEntity.ok(ApiResponse.success("Context fetched", response));
    }

    @PostMapping("/upload-context")
    public ResponseEntity<ApiResponse<String>> uploadAiContext(
            @Valid @RequestBody com.college.admission.dto.request.AiUploadRequest request) {
        String result = aiService.uploadContext(request);
        if (result.equals("Context uploaded successfully")) {
            return ResponseEntity.ok(ApiResponse.success(result, null));
        } else {
            return ResponseEntity.badRequest().body(ApiResponse.error(result));
        }
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<String>> queryAiAssistant(
            @Valid @RequestBody AiChatRequest request,
            @AuthenticationPrincipal User user) {
        
        String userRole = (user != null && user.getRole() != null) ? user.getRole().getName() : "ROLE_STUDENT";
        String aiResponse = aiService.getAiResponse(request, userRole);
        return ResponseEntity.ok(ApiResponse.success("AI response fetched successfully", aiResponse));
    }
}
