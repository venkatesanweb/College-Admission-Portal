package com.college.admission.config;

import com.college.admission.entity.Permission;
import com.college.admission.entity.Role;
import com.college.admission.entity.College;
import com.college.admission.entity.User;
import com.college.admission.repository.PermissionRepository;
import com.college.admission.repository.RoleRepository;
import com.college.admission.repository.CollegeRepository;
import com.college.admission.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final CollegeRepository collegeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Seed Permissions
        Permission readAll = createPermissionIfNotFound("READ_ALL");
        Permission writeAll = createPermissionIfNotFound("WRITE_ALL");
        Permission manageCollege = createPermissionIfNotFound("MANAGE_COLLEGE");
        Permission applyCourse = createPermissionIfNotFound("APPLY_COURSE");

        // Seed Roles
        Role superAdminRole = createRoleIfNotFound("ROLE_SUPER_ADMIN", Set.of(readAll, writeAll));
        Role collegeAdminRole = createRoleIfNotFound("ROLE_COLLEGE_ADMIN", Set.of(manageCollege));
        Role adminRole = createRoleIfNotFound("ROLE_ADMIN", Set.of(manageCollege));
        Role studentRole = createRoleIfNotFound("ROLE_STUDENT", Set.of(applyCourse));

        // Seed Default College
        if (!collegeRepository.existsByName("Central University")) {
            College defaultCollege = College.builder()
                    .name("Central University")
                    .description("Default college for testing")
                    .build();
            collegeRepository.save(defaultCollege);
        }

        String superAdminEmail = "vv6374717300vv@gmail.com";
        Optional<User> existingUser = userRepository.findByEmail(superAdminEmail);
        
        if (existingUser.isEmpty()) {
            User superAdmin = User.builder()
                    .fullName("Super Admin")
                    .email(superAdminEmail)
                    .password(passwordEncoder.encode("Deesan@1216"))
                    .phone("1234567890")
                    .role(superAdminRole)
                    .blocked(false)
                    .twoFactorEnabled(false) 
                    .build();
            userRepository.save(superAdmin);
            log.info("Super Admin account successfully seeded with email: {}", superAdminEmail);
        } else {
            User superAdmin = existingUser.get();
            boolean updated = false;
            if (superAdmin.getRole() == null || !superAdmin.getRole().getName().equals("ROLE_SUPER_ADMIN")) {
                superAdmin.setRole(superAdminRole);
                updated = true;
            }
            superAdmin.setPassword(passwordEncoder.encode("Deesan@1216"));
            updated = true;
            
            if (updated) {
                userRepository.save(superAdmin);
                log.info("Super Admin account successfully updated with email: {}", superAdminEmail);
            }
        }
    }

    private Permission createPermissionIfNotFound(String name) {
        return permissionRepository.findByName(name).orElseGet(() -> {
            Permission permission = Permission.builder().name(name).build();
            return permissionRepository.save(permission);
        });
    }

    private Role createRoleIfNotFound(String name, Set<Permission> permissions) {
        return roleRepository.findByName(name).orElseGet(() -> {
            Role role = Role.builder().name(name).permissions(permissions).build();
            return roleRepository.save(role);
        });
    }
}
