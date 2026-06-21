package com.college.admission.controller;

import com.college.admission.dto.request.CourseRequest;
import com.college.admission.dto.response.ApiResponse;
import com.college.admission.dto.response.AuditLogResponse;
import com.college.admission.dto.response.CourseResponse;
import com.college.admission.entity.Role;
import com.college.admission.entity.College;
import com.college.admission.entity.User;
import com.college.admission.exception.ResourceNotFoundException;
import com.college.admission.repository.CollegeRepository;
import com.college.admission.repository.RoleRepository;
import com.college.admission.repository.UserRepository;
import com.college.admission.service.AuditLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/super-admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final AuditLogService auditLogService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CollegeRepository collegeRepository;
    private final com.college.admission.repository.ChatMessageRepository chatMessageRepository;
    private final com.college.admission.repository.AuditLogRepository auditLogRepository;
    private final com.college.admission.repository.NotificationRepository notificationRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final com.college.admission.service.OtpService otpService;

    @PostMapping("/users/admin")
    public ResponseEntity<ApiResponse<User>> addAdmin(
            @RequestParam Long collegeId,
            @RequestBody com.college.admission.dto.request.RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new com.college.admission.exception.BadRequestException("Email already registered");
        }
        
        Role role = roleRepository.findByName("ROLE_COLLEGE_ADMIN")
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", "ROLE_COLLEGE_ADMIN"));
        
        College college = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new ResourceNotFoundException("College", "id", collegeId));

        User admin = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(role)
                .college(college)
                .blocked(false)
                .department(request.getDepartment())
                .build();
        userRepository.save(admin);
        return ResponseEntity.ok(ApiResponse.success("Admin created successfully", admin));
    }

    @GetMapping("/logs")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<AuditLogResponse> logs = auditLogService.getAllLogs(
                PageRequest.of(page, size, Sort.by("timestamp").descending()));
        return ResponseEntity.ok(ApiResponse.success(logs));
    }

    @PatchMapping("/users/{userId}/block")
    public ResponseEntity<ApiResponse<Void>> blockUser(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        user.setBlocked(true);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("User blocked", null));
    }

    @PatchMapping("/users/{userId}/unblock")
    public ResponseEntity<ApiResponse<Void>> unblockUser(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        user.setBlocked(false);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("User unblocked", null));
    }

    @DeleteMapping("/users/{userId}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }
        
        chatMessageRepository.deleteBySenderId(userId);
        chatMessageRepository.deleteByReceiverId(userId);
        auditLogRepository.deleteByUserId(userId);
        notificationRepository.deleteByUserId(userId);
        
        userRepository.deleteById(userId);
        return ResponseEntity.ok(ApiResponse.success("User deleted successfully", null));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.success(userRepository.findAll()));
    }

    @GetMapping("/colleges")
    public ResponseEntity<ApiResponse<List<College>>> getAllColleges() {
        return ResponseEntity.ok(ApiResponse.success(collegeRepository.findAll()));
    }

    @PostMapping("/colleges")
    public ResponseEntity<ApiResponse<College>> createCollege(@RequestBody College request) {
        if (collegeRepository.existsByName(request.getName())) {
            throw new com.college.admission.exception.BadRequestException("College already exists");
        }
        String slug = request.getName().toLowerCase().replaceAll("[^a-z0-9]", "-") + "-" + java.util.UUID.randomUUID().toString().substring(0, 6);
        College college = College.builder()
                .name(request.getName())
                .description(request.getDescription())
                .uniqueSlug(slug)
                .build();
        return ResponseEntity.ok(ApiResponse.success("College created successfully", collegeRepository.save(college)));
    }
}
