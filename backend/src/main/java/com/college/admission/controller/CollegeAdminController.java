package com.college.admission.controller;

import com.college.admission.dto.request.RegisterRequest;
import com.college.admission.dto.response.ApiResponse;
import com.college.admission.enums.Role;
import com.college.admission.entity.User;
import com.college.admission.exception.ResourceNotFoundException;
import com.college.admission.repository.CollegeRepository;
import com.college.admission.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/college-admin")
@RequiredArgsConstructor
@Transactional
public class CollegeAdminController {

    private final UserRepository userRepository;
    private final CollegeRepository collegeRepository;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/admins")
    public ResponseEntity<ApiResponse<User>> addDepartmentAdmin(
            @RequestBody RegisterRequest request,
            @AuthenticationPrincipal User collegeAdmin) {
            
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new com.college.admission.exception.BadRequestException("Email already registered");
        }
        
        if (request.getDepartment() == null || request.getDepartment().trim().isEmpty()) {
            throw new com.college.admission.exception.BadRequestException("Department is required for Department Admin");
        }

        if (collegeAdmin == null || collegeAdmin.getCollege() == null) {
            throw new com.college.admission.exception.BadRequestException("College Admin is not associated with any college");
        }

        com.college.admission.entity.College college = collegeRepository.findById(collegeAdmin.getCollege().getId())
                .orElseThrow(() -> new com.college.admission.exception.BadRequestException("College not found"));

        User deptAdmin = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(Role.ADMIN)
                .college(college)
                .blocked(false)
                .department(request.getDepartment())
                .build();
                
        userRepository.save(deptAdmin);
        return ResponseEntity.ok(ApiResponse.success("Department Admin created successfully", deptAdmin));
    }

    @GetMapping("/admins")
    public ResponseEntity<ApiResponse<List<User>>> getDepartmentAdmins(@AuthenticationPrincipal User collegeAdmin) {
        if (collegeAdmin == null || collegeAdmin.getCollege() == null) {
            return ResponseEntity.ok(ApiResponse.success(List.of()));
        }
        List<User> deptAdmins = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ADMIN)
                .filter(u -> u.getCollege() != null && u.getCollege().getId().equals(collegeAdmin.getCollege().getId()))
                .toList();
        return ResponseEntity.ok(ApiResponse.success(deptAdmins));
    }

    @DeleteMapping("/admins/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDepartmentAdmin(
            @PathVariable Long id,
            @AuthenticationPrincipal User collegeAdmin) {
        User deptAdmin = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        
        if (collegeAdmin == null || collegeAdmin.getCollege() == null || deptAdmin.getCollege() == null || !deptAdmin.getCollege().getId().equals(collegeAdmin.getCollege().getId())) {
            throw new com.college.admission.exception.BadRequestException("Cannot delete admin from another college");
        }
        
        userRepository.delete(deptAdmin);
        return ResponseEntity.ok(ApiResponse.success("Department Admin deleted successfully", null));
    }

    @GetMapping("/college-info")
    public ResponseEntity<ApiResponse<com.college.admission.entity.College>> getCollegeInfo(
            @AuthenticationPrincipal User collegeAdmin) {
        if (collegeAdmin == null || collegeAdmin.getCollege() == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("College Admin not associated with a college"));
        }
        com.college.admission.entity.College college = collegeRepository.findById(collegeAdmin.getCollege().getId())
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", collegeAdmin.getCollege().getId()));
        return ResponseEntity.ok(ApiResponse.success(college));
    }
}
