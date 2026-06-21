package com.college.admission.repository;

import com.college.admission.entity.Role;
import com.college.admission.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRole(Role role);
    List<User> findByFullNameContainingIgnoreCase(String name);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT u FROM User u WHERE u.role.name = 'ROLE_ADMIN' AND u.college.id = (SELECT a.course.college.id FROM Application a WHERE a.student.id = :studentId)")
    List<User> findAdminsForStudent(@org.springframework.data.repository.query.Param("studentId") Long studentId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT u FROM User u WHERE u.role.name = 'ROLE_ADMIN' AND u.college.id IN (SELECT a.course.college.id FROM Application a WHERE a.student.id = :studentId) AND LOWER(u.department) IN (SELECT LOWER(a.course.department) FROM Application a WHERE a.student.id = :studentId)")
    List<User> findDepartmentAdminsForStudent(@org.springframework.data.repository.query.Param("studentId") Long studentId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT a.student FROM Application a WHERE a.course.college.id = :collegeId")
    List<User> findStudentsForAdminCollege(@org.springframework.data.repository.query.Param("collegeId") Long collegeId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT a.student FROM Application a WHERE a.course.college.id = :collegeId AND LOWER(a.course.department) = LOWER(:department)")
    List<User> findStudentsForDepartment(@org.springframework.data.repository.query.Param("collegeId") Long collegeId, @org.springframework.data.repository.query.Param("department") String department);
}
