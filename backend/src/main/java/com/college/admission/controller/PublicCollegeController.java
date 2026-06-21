package com.college.admission.controller;

import com.college.admission.dto.response.ApiResponse;
import com.college.admission.entity.College;
import com.college.admission.exception.ResourceNotFoundException;
import com.college.admission.repository.CollegeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/colleges")
@RequiredArgsConstructor
public class PublicCollegeController {

    private final CollegeRepository collegeRepository;

    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<College>> getCollegeBySlug(@PathVariable String slug) {
        College college = collegeRepository.findByUniqueSlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("College", "uniqueSlug", slug));
        return ResponseEntity.ok(ApiResponse.success(college));
    }
}
