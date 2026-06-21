package com.college.admission.repository;

import com.college.admission.entity.College;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollegeRepository extends JpaRepository<College, Long> {
    Optional<College> findByName(String name);
    Optional<College> findByUniqueSlug(String uniqueSlug);
    boolean existsByName(String name);
}
