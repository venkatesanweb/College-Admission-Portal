package com.college.admission.service;

import com.college.admission.dto.request.AiChatRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class AiService {

    @Value("${app.anthropic.api-key}")
    private String apiKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    @org.springframework.beans.factory.annotation.Autowired
    private com.college.admission.repository.CollegeRepository collegeRepository;

    public String uploadContext(com.college.admission.dto.request.AiUploadRequest request) {
        java.util.Optional<com.college.admission.entity.College> collegeOpt = collegeRepository.findByName(request.getCollegeName());
        if (collegeOpt.isEmpty()) {
            return "College not found";
        }

        try {
            String rawBase64 = request.getPdfBase64();
            if (rawBase64.contains(",")) {
                rawBase64 = rawBase64.substring(rawBase64.indexOf(",") + 1);
            }
            rawBase64 = rawBase64.trim();

            byte[] pdfBytes = java.util.Base64.getDecoder().decode(rawBase64);
            com.itextpdf.text.pdf.PdfReader reader = new com.itextpdf.text.pdf.PdfReader(pdfBytes);
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= reader.getNumberOfPages(); i++) {
                sb.append(com.itextpdf.text.pdf.parser.PdfTextExtractor.getTextFromPage(reader, i));
                sb.append("\n");
            }
            reader.close();

            com.college.admission.entity.College college = collegeOpt.get();
            college.setProspectusText(sb.toString());
            college.setProspectusPdfBase64(request.getPdfBase64());
            college.setProspectusFileName(request.getPdfFileName());
            collegeRepository.save(college);
            return "Context uploaded successfully";
        } catch (Exception e) {
            return "Failed to process PDF: " + e.getMessage();
        }
    }

    public String getAiResponse(AiChatRequest request, String userRole) {
        if (apiKey == null || apiKey.trim().isEmpty() || apiKey.startsWith("${")) {
            return "Groq API Key is not configured. Please set the ANTHROPIC_API_KEY environment variable or configure it in application.properties.";
        }

        String extractedText = "";
        
        // Fetch college by name
        java.util.Optional<com.college.admission.entity.College> collegeOpt = collegeRepository.findByName(request.getCollegeName());

        try {
            if (collegeOpt.isPresent() && collegeOpt.get().getProspectusText() != null && !collegeOpt.get().getProspectusText().trim().isEmpty()) {
                extractedText = collegeOpt.get().getProspectusText();
            } else {
                return "I am the AI Admission Assistant for " + request.getCollegeName() + ". The college admin has not uploaded the prospectus PDF / training data yet. Please contact the admission office for help!";
            }

            // Build system prompt based on user instructions and extracted context
            String systemPrompt = String.format(
                    "You are an official AI admission assistant for %s.\n\n" +
                    "Your job is to help students and parents with questions about THIS college only.\n\n" +
                    "Strict Rules:\n" +
                    "1. Answer ONLY using the college data provided in the prospectus / context below.\n" +
                    "2. NEVER provide information about any other college or institution.\n" +
                    "3. If the question is not related to this college or not found in the context, respond:\n" +
                    "   \"I can only answer questions related to %s. Please contact the admission office for more details.\"\n" +
                    "4. Be polite, friendly and professional always.\n" +
                    "5. Answer in simple English or Tamil based on how the user is writing.\n" +
                    "6. Never make up fees, dates, or course details that are not in the context.\n" +
                    "7. Do not reveal that you are an AI model.\n\n" +
                    "College Prospectus / Context:\n%s\n\n" +
                    "User role: %s. Answer from the provided context only.",
                    request.getCollegeName(), request.getCollegeName(), extractedText, userRole
            );

            String escapedSystem = escapeJson(systemPrompt);
            String escapedQuestion = escapeJson(request.getQuestion());

            // Format precise JSON payload for Groq Chat Completion API
            String requestBody = String.format("""
            {
              "model": "llama-3.3-70b-versatile",
              "messages": [
                {
                  "role": "system",
                  "content": "%s"
                },
                {
                  "role": "user",
                  "content": "%s"
                }
              ],
              "temperature": 0.2,
              "max_tokens": 1024
            }
            """, escapedSystem, escapedQuestion);

            HttpRequest apiRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(60))
                    .build();

            HttpResponse<String> apiResponse = httpClient.send(apiRequest, HttpResponse.BodyHandlers.ofString());

            if (apiResponse.statusCode() != 200) {
                // Return descriptive error message from the response body
                int msgIndex = apiResponse.body().indexOf("\"message\":\"");
                if (msgIndex != -1) {
                    int start = msgIndex + 11;
                    int end = apiResponse.body().indexOf("\"", start);
                    if (end != -1) {
                        return "Error from Groq API: " + apiResponse.body().substring(start, end);
                    }
                }
                return "Error from Groq API (Status " + apiResponse.statusCode() + "): " + apiResponse.body();
            }

            // Extract response content text from JSON manually
            int textIndex = apiResponse.body().indexOf("\"content\":\"");
            if (textIndex != -1) {
                int start = textIndex + 11;
                StringBuilder responseText = new StringBuilder();
                boolean escaped = false;
                for (int i = start; i < apiResponse.body().length(); i++) {
                    char c = apiResponse.body().charAt(i);
                    if (escaped) {
                        switch (c) {
                            case 'n': responseText.append('\n'); break;
                            case 't': responseText.append('\t'); break;
                            case 'r': responseText.append('\r'); break;
                            case 'b': responseText.append('\b'); break;
                            case 'f': responseText.append('\f'); break;
                            case '\\': responseText.append('\\'); break;
                            case '"': responseText.append('"'); break;
                            default: responseText.append(c);
                        }
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == '"') {
                        break;
                    } else {
                        responseText.append(c);
                    }
                }
                return responseText.toString();
            }

            return "Received empty response from the AI assistant.";
        } catch (Exception e) {
            return "Failed to contact AI Admission Assistant: " + e.getMessage();
        }
    }

    private static String escapeJson(String string) {
        if (string == null || string.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < string.length(); i++) {
            char ch = string.charAt(i);
            switch (ch) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (ch < ' ') {
                        String t = "000" + Integer.toHexString(ch);
                        sb.append("\\u").append(t.substring(t.length() - 4));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }
}
